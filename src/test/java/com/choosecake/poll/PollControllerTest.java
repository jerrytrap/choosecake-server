package com.choosecake.poll;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.choosecake.common.TurnstileVerifier;
import com.choosecake.poll.dto.CreatePollRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PollControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private PollService pollService;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private TurnstileVerifier turnstileVerifier;

    @BeforeEach
    void stubTurnstile() {
        when(turnstileVerifier.verify(any())).thenReturn(true);
    }

    @Test
    void 투표_생성_참여_결과_조회_흐름이_정상_동작한다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        String createResponseBody =
                mockMvc.perform(
                                post("/api/polls")
                                        .contentType("application/json")
                                        .content(objectMapper.writeValueAsString(createRequest)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.options", hasSize(2)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        String code = objectMapper.readTree(createResponseBody).get("code").asText();
        long optionId =
                objectMapper.readTree(createResponseBody).get("options").get(0).get("id").asLong();

        mockMvc.perform(get("/api/polls/" + code)).andExpect(status().isOk());

        mockMvc.perform(
                        post("/api/polls/" + code + "/votes")
                                .contentType("application/json")
                                .content("{\"optionId\": " + optionId + "}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/polls/" + code + "/results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVotes").value(1));
    }

    @Test
    void 질문이_25자를_초과하면_생성이_거부된다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("가".repeat(26), List.of("한식", "중식"), null, "test-token");

        mockMvc.perform(
                        post("/api/polls")
                                .contentType("application/json")
                                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 선택지_텍스트가_40자를_초과하면_생성이_거부된다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest(
                        "점심 뭐 먹지?", List.of("가".repeat(41), "중식"), null, "test-token");

        mockMvc.perform(
                        post("/api/polls")
                                .contentType("application/json")
                                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 형식에_맞지_않는_코드로_조회하면_400이_반환된다() throws Exception {
        mockMvc.perform(get("/api/polls/abcdef"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void turnstile_검증에_실패하면_생성이_거부된다() throws Exception {
        when(turnstileVerifier.verify(eq("bad-token"))).thenReturn(false);

        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "bad-token");

        mockMvc.perform(
                        post("/api/polls")
                                .contentType("application/json")
                                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TURNSTILE_VERIFICATION_FAILED"));
    }

    @Test
    void 투표자_쿠키가_없어도_투표가_처리되고_쿠키가_발급된다() throws Exception {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");
        Long optionId = poll.getOptions().get(0).getId();

        MvcResult result =
                mockMvc.perform(
                                post("/api/polls/" + poll.getCode() + "/votes")
                                        .contentType("application/json")
                                        .content("{\"optionId\": " + optionId + "}"))
                        .andExpect(status().isNoContent())
                        .andReturn();

        assertThat(result.getResponse().getCookie("voter_token")).isNotNull();
    }

    @Test
    void 생성자가_마감하면_이후_투표는_거부된다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        MvcResult createResult =
                mockMvc.perform(
                                post("/api/polls")
                                        .contentType("application/json")
                                        .content(objectMapper.writeValueAsString(createRequest)))
                        .andExpect(status().isOk())
                        .andReturn();

        var createResponseJson =
                objectMapper.readTree(createResult.getResponse().getContentAsString());
        String code = createResponseJson.get("code").asText();
        long optionId = createResponseJson.get("options").get(0).get("id").asLong();
        Cookie creatorCookie = createResult.getResponse().getCookie("creator_token");

        mockMvc.perform(post("/api/polls/" + code + "/close").cookie(creatorCookie))
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        post("/api/polls/" + code + "/votes")
                                .contentType("application/json")
                                .content("{\"optionId\": " + optionId + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void 같은_생성자_쿠키로_두번째_투표를_만들면_거부된다() throws Exception {
        CreatePollRequest firstRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        MvcResult firstResult =
                mockMvc.perform(
                                post("/api/polls")
                                        .contentType("application/json")
                                        .content(objectMapper.writeValueAsString(firstRequest)))
                        .andExpect(status().isOk())
                        .andReturn();

        Cookie creatorCookie = firstResult.getResponse().getCookie("creator_token");

        CreatePollRequest secondRequest =
                new CreatePollRequest("저녁 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        mockMvc.perform(
                        post("/api/polls")
                                .cookie(creatorCookie)
                                .contentType("application/json")
                                .content(objectMapper.writeValueAsString(secondRequest)))
                .andExpect(status().isConflict());
    }

    @Test
    void 투표를_삭제하면_같은_쿠키로_다시_만들_수_있다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        MvcResult createResult =
                mockMvc.perform(
                                post("/api/polls")
                                        .contentType("application/json")
                                        .content(objectMapper.writeValueAsString(createRequest)))
                        .andExpect(status().isOk())
                        .andReturn();

        String code =
                objectMapper
                        .readTree(createResult.getResponse().getContentAsString())
                        .get("code")
                        .asText();
        Cookie creatorCookie = createResult.getResponse().getCookie("creator_token");

        mockMvc.perform(delete("/api/polls/" + code).cookie(creatorCookie))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/polls/" + code)).andExpect(status().isNotFound());

        CreatePollRequest secondRequest =
                new CreatePollRequest("저녁 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        mockMvc.perform(
                        post("/api/polls")
                                .cookie(creatorCookie)
                                .contentType("application/json")
                                .content(objectMapper.writeValueAsString(secondRequest)))
                .andExpect(status().isOk());
    }

    @Test
    void 생성자_쿠키로_내_투표_목록을_조회할_수_있다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        MvcResult createResult =
                mockMvc.perform(
                                post("/api/polls")
                                        .contentType("application/json")
                                        .content(objectMapper.writeValueAsString(createRequest)))
                        .andExpect(status().isOk())
                        .andReturn();

        Cookie creatorCookie = createResult.getResponse().getCookie("creator_token");

        mockMvc.perform(get("/api/polls/mine").cookie(creatorCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/polls/mine")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void 생성자_쿠키_없이_결과_스트림에_접속하면_거부된다() throws Exception {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token"),
                        "creator-1");

        mockMvc.perform(get("/api/polls/" + poll.getCode() + "/results/stream"))
                .andExpect(status().isForbidden());
    }

    @Test
    void 생성자_쿠키로_결과_스트림에_접속하면_초기_스냅샷을_받는다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null, "test-token");

        MvcResult createResult =
                mockMvc.perform(
                                post("/api/polls")
                                        .contentType("application/json")
                                        .content(objectMapper.writeValueAsString(createRequest)))
                        .andExpect(status().isOk())
                        .andReturn();

        String code =
                objectMapper
                        .readTree(createResult.getResponse().getContentAsString())
                        .get("code")
                        .asText();
        Cookie creatorCookie = createResult.getResponse().getCookie("creator_token");

        MvcResult streamResult =
                mockMvc.perform(get("/api/polls/" + code + "/results/stream").cookie(creatorCookie))
                        .andReturn();

        assertThat(streamResult.getResponse().getContentAsString()).contains(code);
    }
}
