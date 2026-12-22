package com.choosecake.poll;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.choosecake.poll.dto.CreatePollRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PollControllerTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private PollService pollService;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void 투표_생성_참여_결과_조회_흐름이_정상_동작한다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null);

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
                                .header("X-Voter-Token", "voter-1")
                                .contentType("application/json")
                                .content("{\"optionId\": " + optionId + "}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/polls/" + code + "/results"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVotes").value(1));
    }

    @Test
    void 투표자_토큰_없이_투표하면_400_에러가_발생한다() throws Exception {
        Poll poll =
                pollService.createPoll(
                        new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null));
        Long optionId = poll.getOptions().get(0).getId();

        mockMvc.perform(
                        post("/api/polls/" + poll.getCode() + "/votes")
                                .contentType("application/json")
                                .content("{\"optionId\": " + optionId + "}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 생성자가_마감하면_이후_투표는_거부된다() throws Exception {
        CreatePollRequest createRequest =
                new CreatePollRequest("점심 뭐 먹지?", List.of("한식", "중식"), null);

        String createResponseBody =
                mockMvc.perform(
                                post("/api/polls")
                                        .contentType("application/json")
                                        .content(objectMapper.writeValueAsString(createRequest)))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        var createResponseJson = objectMapper.readTree(createResponseBody);
        String code = createResponseJson.get("code").asText();
        String adminToken = createResponseJson.get("adminToken").asText();
        long optionId = createResponseJson.get("options").get(0).get("id").asLong();

        mockMvc.perform(post("/api/polls/" + code + "/close").header("X-Admin-Token", adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        post("/api/polls/" + code + "/votes")
                                .header("X-Voter-Token", "voter-1")
                                .contentType("application/json")
                                .content("{\"optionId\": " + optionId + "}"))
                .andExpect(status().isConflict());
    }
}
