# attendance-system-kouki — 勤怠管理システム（後期版）

**出勤／退勤／休憩の打刻**、**勤怠履歴の参照**、**残業・休暇申請ワークフロー**、**シフト管理**、**CSV 出力**、**ダッシュボード**を備えた学習用 Web アプリです。  
後期課題向けに **Spring Boot 3 + Spring Security + Spring Data JPA + Thymeleaf** を前提とした構成例でまとめています。

> **注**: 本 README はテンプレートです。実際のクラス名・パス構成が異なる場合は読み替えてください。Mermaid のコードブロックは **`mermaid`（小文字）** を使用し、行内コメント（`--`）は使っていません。

---

## 目次

- [機能](#機能)
- [アーキテクチャ](#アーキテクチャ)
- [ディレクトリ構成](#ディレクトリ構成)
- [セットアップと起動](#セットアップと起動)
- [サンプルアカウント](#サンプルアカウント)
- [ユーザーストーリー](#ユーザーストーリー)
- [ユースケース図（Mermaid）](#ユースケース図mermaid)
- [画面遷移図（Mermaid）](#画面遷移図mermaid)
- [ER 図（Mermaid）](#er-図mermaid)
- [クラス図（Mermaid）](#クラス図mermaid)
- [クラス設計表（責務・主要メソッド）](#クラス設計表責務主要メソッド)
- [用語辞書](#用語辞書)
- [ライセンス](#ライセンス)

---

## 機能

**従業員**
- 出勤／退勤／休憩開始／休憩終了の打刻
- 自分の勤怠履歴の検索・閲覧（期間・並び順）
- 休暇申請（有給・代休 等）とステータス確認
- 残業申請（時間外）とステータス確認

**管理者**
- 全社員の勤怠一覧（フィルタ／ソート）
- 休暇・残業申請の承認／却下
- シフト（勤務日・時間帯）管理
- CSV 出力（期間・部署・ユーザーなど条件付き）
- ユーザー管理（権限／有効化）
- ダッシュボード（本日出勤状況／申請件数／残業集計）

---

## アーキテクチャ

- **言語／ランタイム**: Java 17+
- **フレームワーク**: Spring Boot 3, Spring MVC, Spring Security, Spring Data JPA
- **テンプレート**: Thymeleaf（`templates/*.html`）
- **DB**: PostgreSQL（`schema.sql` / `data.sql` で初期化）
- **ビルド**: Maven
- **構成パターン**: Entity / Repository / Service / Controller / Config / View

---

## ディレクトリ構成

```text
attendance-system-kouki/
├─ pom.xml
├─ src/
│  └─ main/
│     ├─ java/com/example/attendance/
│     │  ├─ AttendanceSystemApplication.java
│     │  ├─ config/
│     │  │  └─ SecurityConfig.java
│     │  ├─ controller/
│     │  │  ├─ AuthController.java
│     │  │  ├─ EmployeeController.java
│     │  │  ├─ AdminController.java
│     │  │  └─ ApiController.java
│     │  ├─ entity/
│     │  │  ├─ User.java
│     │  │  ├─ Attendance.java
│     │  │  ├─ Shift.java
│     │  │  └─ LeaveRequest.java
│     │  ├─ repository/
│     │  │  ├─ UserRepository.java
│     │  │  ├─ AttendanceRepository.java
│     │  │  ├─ ShiftRepository.java
│     │  │  └─ LeaveRequestRepository.java
│     │  └─ service/
│     │     ├─ AttendanceService.java
│     │     ├─ ShiftService.java
│     │     └─ LeaveService.java
│     └─ resources/
│        ├─ application.properties
│        ├─ schema.sql
│        ├─ data.sql
│        ├─ static/css/style.css
│        └─ templates/
│           ├─ login.html
│           ├─ dashboard_employee.html
│           ├─ dashboard_admin.html
│           ├─ attendance_punch.html
│           ├─ attendance_history.html
│           ├─ leave_list.html
│           ├─ leave_apply.html
│           ├─ admin_attendance_list.html
│           ├─ admin_approvals.html
│           ├─ admin_shifts.html
│           └─ admin_users.html
```

## セットアップと起動
1) 事前準備
 - Java 17+
 - Maven 3.9+
 - PostgreSQL 15+

2) DB 接続設定（環境に合わせて修正）
 - src/main/resources/application.properties:
```text
spring.datasource.url=jdbc:postgresql://localhost:5432/attendance_db
spring.datasource.username=attendance_app
spring.datasource.password=password

spring.jpa.hibernate.ddl-auto=none
spring.sql.init.mode=always
spring.sql.init.schema-locations=classpath:/schema.sql
spring.sql.init.data-locations=classpath:/data.sql

server.port=8080
```

3) スキーマ初期化（例）
 - schema.sql
```text
CREATE TABLE users(
  id SERIAL PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(255) UNIQUE NOT NULL,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL,      -- EMPLOYEE / ADMIN
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE attendance(
  id SERIAL PRIMARY KEY,
  user_id INT NOT NULL REFERENCES users(id),
  work_date DATE NOT NULL,
  check_in TIMESTAMP,
  check_out TIMESTAMP,
  break_start TIMESTAMP,
  break_end TIMESTAMP,
  note TEXT
);

CREATE TABLE shift(
  id SERIAL PRIMARY KEY,
  user_id INT NOT NULL REFERENCES users(id),
  work_date DATE NOT NULL,
  start_time TIME,
  end_time TIME
);

CREATE TABLE leave_request(
  id SERIAL PRIMARY KEY,
  user_id INT NOT NULL REFERENCES users(id),
  type VARCHAR(20) NOT NULL,      -- PAID / COMP / SICK
  from_date DATE NOT NULL,
  to_date DATE NOT NULL,
  hours NUMERIC(5,2),
  status VARCHAR(20) NOT NULL,    -- PENDING / APPROVED / REJECTED
  reason TEXT,
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);
```
4) 起動
```text
mvn spring-boot:run
# → http://localhost:8080/
```

## サンプルアカウント
| 役割       | メール                                           | パスワード     |
| -------- | --------------------------------------------- | --------- |
| ADMIN    | [admin@example.com](mailto:admin@example.com) | adminpass |
| EMPLOYEE | [taro@example.com](mailto:taro@example.com)   | password  |

## ユーザーストーリー
 - 従業員として、スマホでワンタップ打刻し、履歴・残業・休暇申請まで完結したい。
 - 管理者として、本日の出勤状況を把握し、申請を承認、シフト確定、月次CSVを出力したい。

## ユースケース図
```mermaid
flowchart LR
  classDef actor fill:#eef3ff,stroke:#3355ff,stroke-width:1px,color:#002255,font-weight:bold;

  EMP["従業員"]:::actor
  ADM["管理者"]:::actor

  UC1((打刻：出勤/退勤/休憩))
  UC2((勤怠履歴の閲覧))
  UC3((残業/休暇申請))
  UC4((勤怠一覧の確認))
  UC5((申請の承認/却下))
  UC6((シフト管理))
  UC7((CSV出力))
  UC8((ユーザー管理))

  EMP --> UC1
  EMP --> UC2
  EMP --> UC3

  ADM --> UC4
  ADM --> UC5
  ADM --> UC6
  ADM --> UC7
  ADM --> UC8
```

## 画面遷移図
```mermaid
flowchart TB
  Login["/login ログイン"] -->|EMPLOYEE| EmpDash["従業員ダッシュボード"]
  Login -->|ADMIN| AdmDash["管理者ダッシュボード"]
  Login -->|失敗| LoginErr["エラー表示"]

  EmpDash --> Punch["打刻画面（出勤/退勤/休憩）"]
  EmpDash --> MyHist["勤怠履歴（期間検索）"]
  EmpDash --> MyLeave["申請（残業/休暇）"]

  AdmDash --> AttList["勤怠一覧（フィルタ/ソート）"]
  AdmDash --> Approvals["申請承認/却下"]
  AdmDash --> ShiftMgmt["シフト管理"]
  AdmDash --> Csv["CSV出力"]
  AdmDash --> UserMgmt["ユーザー管理"]

  Punch --> EmpDash
  MyHist --> EmpDash
  MyLeave --> EmpDash

  AttList --> AdmDash
  Approvals --> AdmDash
  ShiftMgmt --> AdmDash
  Csv --> AdmDash
  UserMgmt --> AdmDash
```

## ER 図
```mermaid
erDiagram
  USERS {
    int      id
    string   name
    string   email
    string   password
    string   role
    boolean  enabled
    datetime created_at
  }

  ATTENDANCE {
    int      id
    int      user_id
    date     work_date
    datetime check_in
    datetime check_out
    datetime break_start
    datetime break_end
    string   note
  }

  SHIFT {
    int      id
    int      user_id
    date     work_date
    time     start_time
    time     end_time
  }

  LEAVE_REQUEST {
    int      id
    int      user_id
    string   type
    date     from_date
    date     to_date
    float    hours
    string   status
    string   reason
    datetime created_at
    datetime updated_at
  }

  USERS ||--o{ ATTENDANCE : has
  USERS ||--o{ SHIFT : has
  USERS ||--o{ LEAVE_REQUEST : has
```

## クラス図
```mermaid
classDiagram
  class User {
    +Long id
    +String name
    +String email
    +String password
    +String role
    +boolean enabled
    +LocalDateTime createdAt
  }

  class Attendance {
    +Long id
    +User user
    +LocalDate workDate
    +LocalDateTime checkIn
    +LocalDateTime checkOut
    +LocalDateTime breakStart
    +LocalDateTime breakEnd
    +String note
  }

  class Shift {
    +Long id
    +User user
    +LocalDate workDate
    +LocalTime startTime
    +LocalTime endTime
  }

  class LeaveRequest {
    +Long id
    +User user
    +String type
    +LocalDate fromDate
    +LocalDate toDate
    +Double hours
    +String status
    +String reason
    +LocalDateTime createdAt
    +LocalDateTime updatedAt
  }

  class UserRepository
  class AttendanceRepository
  class ShiftRepository
  class LeaveRequestRepository

  class AttendanceService {
    +void punchIn(Long userId)
    +void punchOut(Long userId)
    +void breakStart(Long userId)
    +void breakEnd(Long userId)
    +java.util.List findByUserAndRange(Long userId, java.time.LocalDate from, java.time.LocalDate to)
  }

  class ShiftService {
    +void upsert(Long userId, java.time.LocalDate date, java.time.LocalTime start, java.time.LocalTime end)
  }

  class LeaveService {
    +Long apply(Long userId, String type, java.time.LocalDate from, java.time.LocalDate to, Double hours, String reason)
    +void approve(Long requestId)
    +void reject(Long requestId, String reason)
  }

  class AuthController
  class EmployeeController
  class AdminController
  class ApiController
  class SecurityConfig
  class AttendanceSystemApplication

  Attendance --> User
  Shift --> User
  LeaveRequest --> User

  UserRepository --> User
  AttendanceRepository --> Attendance
  ShiftRepository --> Shift
  LeaveRequestRepository --> LeaveRequest

  AttendanceService --> AttendanceRepository
  ShiftService --> ShiftRepository
  LeaveService --> LeaveRequestRepository

  EmployeeController --> AttendanceService
  EmployeeController --> LeaveService
  AdminController --> AttendanceService
  AdminController --> LeaveService
  AdminController --> ShiftService
  ApiController --> AttendanceService
  ApiController --> LeaveService
  AuthController --> SecurityConfig
```

## クラス設計表（責務・主要メソッド）
| クラス                  | 役割（責務）        | 主要メソッド                                                | 共同作業相手                                              |
| -------------------- | ------------- | ----------------------------------------------------- | --------------------------------------------------- |
| `User`               | ユーザー（従業員/管理者） | getter/setter                                         | `UserRepository`                                    |
| `Attendance`         | 勤怠打刻レコード      | getter/setter                                         | `AttendanceRepository`, `User`                      |
| `Shift`              | シフトレコード       | getter/setter                                         | `ShiftRepository`, `User`                           |
| `LeaveRequest`       | 休暇/残業申請       | getter/setter                                         | `LeaveRequestRepository`, `User`                    |
| `AttendanceService`  | 打刻・勤怠照会ロジック   | `punchIn/out`, `breakStart/end`, `findByUserAndRange` | `AttendanceRepository`                              |
| `ShiftService`       | シフト管理ロジック     | `upsert`                                              | `ShiftRepository`                                   |
| `LeaveService`       | 申請ワークフロー      | `apply`, `approve`, `reject`                          | `LeaveRequestRepository`                            |
| `EmployeeController` | 従業員向け機能       | 画面/APIハンドラ                                            | `AttendanceService`, `LeaveService`                 |
| `AdminController`    | 管理者機能         | 一覧/承認/CSV/シフト/ユーザー                                    | `AttendanceService`, `LeaveService`, `ShiftService` |
| `ApiController`      | JSON API（任意）  | 参照/集計                                                 | サービス各種                                              |
| `AuthController`     | 認証画面          | `/login`, `/logout`                                   | `SecurityConfig`                                    |
| `SecurityConfig`     | 認証/認可設定       | `SecurityFilterChain`                                 | すべて                                                 |

## 用語辞書
| 用語       | 意味                        |
| -------- | ------------------------- |
| 打刻       | 出勤・退勤・休憩開始・休憩終了の時刻を記録すること |
| 勤怠履歴     | 指定期間内の打刻記録                |
| 申請       | 従業員が起票する休暇/残業の申請（承認フロー有り） |
| シフト      | 勤務予定（開始/終了時刻）             |
| 役割（role） | `EMPLOYEE` / `ADMIN`      |
| CSV 出力   | 条件に応じた勤怠・申請データのダウンロード     |

## ライセンス
 - 教育目的のサンプル。必要に応じてプロジェクト方針に合わせて追記してください。
```text
::contentReference[oaicite:0]{index=0}
```
