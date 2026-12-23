---
name: create-pr
description: 현재 브랜치에서 작업하던 내용을 바탕으로 PR을 생성한다.
argument-hint: "[합쳐질 브랜치, 예: dev]"
disable-model-invocation: true
allowed-tools: Read Grep Bash(git status *) Bash(git diff *) Bash(git log *)
---

이 스킬은 PR 생성과 리뷰 등록까지만 한다. 어떤 경우에도 코드를 수정하지 않는다.
합쳐질 브랜치는 "$ARGUMENTS"다.
합쳐질 브랜치가 release고, 현재 브랜치가 dev라면 코드리뷰는 진행하지 않고, 변경 사항만 요약으로 남긴 후 PR을 생성하고 마무리한다.

1. 커밋되지 않은 변경이 있으면 멈추고 확인을 요청한다.
2. 현재 브랜치가 합쳐질 브랜치라면 새 브랜치를 만든다.
3. `./gradlew test`를 실행한다. 실패하면 멈추고 원인을 알린다.
4. 푸시하고 `gh pr create --base <합쳐질 브랜치>`로 PR을 만든다.
   - 제목과 본문은 CLAUDE.md의 규칙을 따른다.
5. PR 번호를 넘겨 review-code 스킬을 실행한다. 단, 문서만 수정했다면 코드 리뷰는 진행하지 않는다.
   코멘트 등록(인라인)까지 그 스킬이 처리하므로 여기서 따로 남기지 않는다.
6. PR 링크와 리뷰 요약을 알려주고 끝낸다. 코드는 수정하지 않는다.
   리뷰에서 나온 항목은 사용자가 요청하기 전까지 수정하지 않는다.