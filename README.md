# user-notification-msa

## 1. Unit Test 실행 결과

![Unit Test 실행 결과](docs/images/unit-test-result.png)

## 2. GraphQL Store / Find 실행 결과

### 신규 유저 등록 (`createUser`)

![GraphQL createUser 실행 결과](docs/images/graphql-create-user.png)

### 중복 이메일 등록 예외 (`409 / CONFLICT`)

![GraphQL 중복 이메일 에러 결과](docs/images/graphql-duplicate-error.png)

### 유저 조회 (`user`, `userByEmail`, `users`, `usersByName`)

![GraphQL find 쿼리 실행 결과](docs/images/graphql-find-users.png)

## 3. Notification Service 로그

위에서 등록한 `홍길동`(`91011b3f-a360-4986-9577-463403c734c6`)과 추가로 등록한 `김철수`(`8b8ec97e-8b4b-4f14-a28d-29dd5c544f89`)의 가입 이벤트가 `user-service`에서 발행되어 `notification-service`에서 처리된 로그입니다.

```text
# user-service
2026-12-02T23:45:22.486+09:00  INFO 3024 --- [user-service] [nio-8081-exec-7] c.m.u.a.o.m.RabbitUserEventPublisher     : Published user created event. exchange=user.events, routingKey=user.created.v1, eventId=cd1c07e1-e529-422d-a9f5-61207dec6996, userId=91011b3f-a360-4986-9577-463403c734c6
2026-12-02T23:46:24.350+09:00  INFO 3024 --- [user-service] [io-8081-exec-10] c.m.u.a.o.m.RabbitUserEventPublisher     : Published user created event. exchange=user.events, routingKey=user.created.v1, eventId=3cc336e5-36da-4cc2-90b4-2351d1aeb597, userId=8b8ec97e-8b4b-4f14-a28d-29dd5c544f89

# notification-service
2026-12-02T23:45:22.661+09:00  INFO 71172 --- [notification-service] [ntContainer#0-1] c.m.n.a.i.m.UserCreatedEventConsumer     : Received user created event. eventId=cd1c07e1-e529-422d-a9f5-61207dec6996, eventType=user.created, schemaVersion=1.0, source=user-service
2026-12-02T23:45:22.679+09:00  INFO 71172 --- [notification-service] [ntContainer#0-1] c.m.n.a.o.e.LoggingEmailSenderAdapter    : 이메일 발송 완료 - userId=91011b3f-a360-4986-9577-463403c734c6, name=홍길동, email=hong@example.com, subject=홍길동님, 가입을 환영합니다!, eventId=cd1c07e1-e529-422d-a9f5-61207dec6996
2026-12-02T23:46:24.385+09:00  INFO 71172 --- [notification-service] [ntContainer#0-1] c.m.n.a.i.m.UserCreatedEventConsumer     : Received user created event. eventId=3cc336e5-36da-4cc2-90b4-2351d1aeb597, eventType=user.created, schemaVersion=1.0, source=user-service
2026-12-02T23:46:24.387+09:00  INFO 71172 --- [notification-service] [ntContainer#0-1] c.m.n.a.o.e.LoggingEmailSenderAdapter    : 이메일 발송 완료 - userId=8b8ec97e-8b4b-4f14-a28d-29dd5c544f89, name=김철수, email=kim@example.com, subject=김철수님, 가입을 환영합니다!, eventId=3cc336e5-36da-4cc2-90b4-2351d1aeb597
```

![Notification Service 로그 캡처](docs/images/notification-service-log.png)

## 4. MQ 전송 실패 시 복구 아키텍처

현재 코드는 커밋 직후 `@TransactionalEventListener(AFTER_COMMIT)`에서 RabbitMQ로 바로 발행하는 구조라, 브로커 장애가 발생하면 이벤트가 유실됩니다. 또한 요청 스레드에서 동기로 발행하기 때문에 브로커 응답이 느려지면 API 응답도 같이 지연됩니다.

브로커 장애 후 복구되었을 때 메시지 손실 없이 자동으로 다시 처리되게 하려면 Transactional Outbox 패턴으로 구조를 분리할 수 있습니다.

```text
[user-service]
  회원가입 요청 -> users 저장 + outbox 저장 (같은 트랜잭션) -> 응답 반환

[Relay / Scheduler]
  미전송(PENDING) 이벤트 조회 -> RabbitMQ 발행
  - 전송 성공(ACK) 시 SENT로 상태 변경
  - 전송 실패 시 PENDING 유지 후 재시도

[notification-service]
  메시지 수신 -> 이미 처리한 eventId인지 확인
  - 최초 수신이면 메일 발송 후 ACK
  - 반복 실패 시 DLQ로 이동
```

### Outbox 테이블에 이벤트 함께 저장
회원 정보를 `users` 테이블에 저장할 때 같은 DB 트랜잭션 안에서 `outbox` 테이블에도 발행할 이벤트를 함께 저장합니다. 회원가입이 커밋되면 이벤트도 DB에 남고, 롤백되면 같이 취소됩니다.

### 비동기 발행 및 자동 복구
별도의 스케줄러나 CDC를 통해 아직 전송되지 않은(`PENDING`) 이벤트를 읽어 RabbitMQ로 발행합니다. 발행 로직이 API 요청 스레드와 분리되므로 브로커가 느려지거나 내려가도 회원가입 API에는 영향을 주지 않습니다.

RabbitMQ에서 정상 수신(ACK)이 확인된 건만 상태를 `SENT`로 변경하고, 브로커 다운이나 네트워크 오류로 실패한 건은 `PENDING` 상태로 남겨두고 일정 간격으로 재시도합니다. 브로커가 복구되면 쌓여 있던 이벤트들이 다음 주기에 자동으로 이어서 발행됩니다.

### 중복 수신 방지와 DLQ
재시도 과정에서 네트워크 지연 등으로 같은 메시지가 두 번 전달될 수 있기 때문에, `notification-service`에서는 처리한 `eventId`를 기록해 두고 이미 처리한 이벤트가 다시 오면 메일을 중복 발송하지 않도록 멱등하게 처리합니다. 일시적인 장애가 아니라 데이터 오류 등으로 계속 실패하는 메시지는 재시도 횟수 초과 시 DLQ로 보내 격리한 뒤 확인하고 재처리합니다.
