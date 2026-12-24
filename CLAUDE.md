# 프로젝트 개요
현장에서 간편하게 사용하는 투표 서비스

## 기술 스택
- Java, Spring Boot
- MySQL
- JUnit 5

## 빌드/테스트 명령어
- `./gradlew bootRun` -- 개발 서버 실행
- `./gradlew test` -- 단위/통합 테스트 실행
- `./gradlew spotlessCheck` -- 코드 포맷 검사
- `./gradlew spotlessApply` -- 코드 포맷 자동 적용

## 코드 규칙
- 코드는 Google Java Format(AOSP) 스타일로 작성, Spotless로 검사한다.
- 각 도메인 패키지 안에는 해당 도메인의 Entity, Repository, Service, Controller를 함께 둔다. DTO는 도메인 패키지 하위 `dto/` 서브패키지에 둔다.
- Entity/Repository/Service/Controller/DTO 외의 보조 기능(코드 생성, 쿠키 처리, SSE 전송, 스케줄 정리 등)은 역할 단위로 도메인 패키지 하위 서브패키지(예: `code/`, `cookie/`, `sse/`, `cleanup/`)로 분리한다.
- DTO는 Java record로 작성, 요청 DTO에 jakarta.validation 어노테이션으로 검증한다.
- 모든 비즈니스 예외는 ErrorCode enum + BusinessException 하나로 통일한다.

## 커밋
- 한국어로 작성하고 `<prefix>: <내용>` 형식을 쓴다.
- prefix: feat, fix, refactor, test, docs, chore
- 제목은 50자 이내, 명사형으로 끝낸다.
- 한 커밋에는 한 가지 변경만 담는다.
- 코드 리뷰 결과는 사용자가 수정을 요청하기 전까지 반영하지 않는다.

## PR
- 한국어로 작성하고 `<내용>` 형식을 쓴다.
- 제목은 50자 이내, 명사형으로 끝낸다.
- 본문은 요약, 변경 내용만 작성한다.
- 변경 내용에 맞는 라벨을 단다. (라벨: chore, docs, feat, fix, refactor) 애매하면 여러 개를 단다.
- `dev`→`release` 배포용 PR은 content 라벨 없이 `release` 라벨만 단다.

## 브랜치
- 영어로 작성하고 `<prefix>/<기능>` 형식을 쓴다.
- prefix: feat, fix, refactor, test, docs, chore
