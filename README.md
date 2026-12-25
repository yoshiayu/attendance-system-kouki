# 勤怠管理システム（後期審査会・Spring Boot基礎サンプル）

テーマが決まらないチームが、動くサンプルを読み解き、自分たちで要件を考え、機能を追加するための出発点です。完成品を提出する課題ではありません。

## 1. 実装済みの機能

- 社員選択（架空の社員A・B・C）
- 出勤・退勤・休憩開始・休憩終了の打刻
- 社員別の勤怠履歴と全社員の勤怠一覧
- 二重打刻・不正な打刻順序の防止
- PostgreSQLへの保存（再起動しても記録は消えません）

**注意：ログイン・認証・権限管理はありません。** 社員選択は本人確認ではなく、誰でも架空の社員を選択できます。ローカルPC（127.0.0.1）専用の教材であり、実データや外部公開には使わないでください。
1日1勤怠、同日内の勤務、休憩は1回まで（休憩なしも可）をサンプルの仕様とします。夜勤・日付をまたぐ勤務・同時打刻への対策・修正申請は追加課題です。

## 2. 使用技術

| 項目 | 技術 |
| --- | --- |
| 言語 | Java 21 |
| ビルド | Gradle 8.14.3（Groovy DSL・Wrapper） |
| フレームワーク | Spring Boot 3.5.8 / Spring MVC |
| DB | PostgreSQL 15以上 / Spring Data JPA |
| 画面 | HTML / CSS / Thymeleaf |

Lombok、Spring Security、REST API、Stream API、ラムダ式はメインコードでは使用しません。GET・POSTはそれぞれ明示し、getter / setter、コンストラクタを通常のJavaで記述します。

## 3. 起動手順

### 事前準備

Java 21とPostgreSQLをインストールし、PostgreSQLを起動してください。Gradleの個別インストールは不要です。初回はWrapper・依存ライブラリの取得にインターネット接続が必要です。

### DB作成（初回のみ）

旧版のDBと混ざらないよう、**新しいデータベース**を使います。pgAdminのQuery Tool、または管理権限を持つユーザーでpsqlを開き、以下を個別に実行してください。すでに同名のロールやDBがある場合は再作成せず、接続情報を確認してください。

```sql
CREATE ROLE attendance_app WITH LOGIN PASSWORD '自分で決めた学習用パスワード';
CREATE DATABASE attendance_kouki_db OWNER attendance_app;
```

`src/main/resources/application.properties` の初期値はホスト localhost、ポート5432、DB名 attendance_kouki_db、ユーザー attendance_app です。変更が必要なら自分の環境に合わせてください。パスワードは環境変数 DB_PASSWORD で渡します（GitHubにコミットしないこと）。

macOS / Linux:
```bash
git clone https://github.com/yoshiayu/attendance-system-kouki.git
cd attendance-system-kouki
export DB_PASSWORD='自分で決めた学習用パスワード'
./gradlew bootRun
```

Windows PowerShell:
```powershell
git clone https://github.com/yoshiayu/attendance-system-kouki.git
cd attendance-system-kouki
$env:DB_PASSWORD = '自分で決めた学習用パスワード'
.\gradlew.bat bootRun
```

講師確認用ブランチで試す場合は、clone後に `git switch education/spring-basics-gradle` を実行してください。mainにマージされた後は不要です。

ブラウザで http://127.0.0.1:8080 を開きます。停止は Ctrl+C です。
`schema.sql` と `data.sql` でテーブルと架空の社員データを初期化します。再起動時は既存のデータを削除しません。

起動できない場合:
- `java -version` でJava 21を確認
- PostgreSQLが起動しているか、DB名・ロール名・パスワードを確認
- 8080番ポートを別アプリが使っていないか確認
- IDEではMavenではなく Gradle プロジェクトとしてインポート

## 4. ディレクトリ構成

```text
attendance-system-kouki/
├── build.gradle
├── settings.gradle
├── gradlew / gradlew.bat
├── gradle/wrapper/
├── docs/
│   ├── development-task.md
│   └── test-checklist.md
└── src/
    ├── main/
    │   ├── java/com/example/attendancesystem/
    │   │   ├── AttendanceSystemCompleteApplication.java
    │   │   ├── controller/AttendanceController.java
    │   │   ├── service/AttendanceService.java
    │   │   ├── repository/
    │   │   │   ├── AttendanceRepository.java
    │   │   │   └── UserRepository.java
    │   │   └── entity/
    │   │       ├── Attendance.java
    │   │       └── User.java
    │   └── resources/
    │       ├── application.properties
    │       ├── schema.sql / data.sql
    │       ├── static/css/style.css
    │       └── templates/
    │           ├── index.html
    │           ├── employee_dashboard.html
    │           └── admin_dashboard.html
    └── test/java/...
```

## 5. 処理の流れを理解する

```mermaid
flowchart LR
    B[ブラウザ] --> C[Controller]
    C --> S[Service]
    S --> R[Repository]
    R --> DB[(PostgreSQL)]
    DB --> R
    R --> S
    S --> C
    C --> V[Thymeleaf]
    V --> B
```

| 層 | 役割 |
| --- | --- |
| Controller | リクエストを受け取り、Serviceを呼び、画面遷移を決める |
| Service | 打刻のルールや処理順序を判断する |
| Repository | DBへの検索・保存を行う |
| Entity | DBの行をJavaのオブジェクトとして表す |
| Thymeleaf | Modelから受け取った値でHTMLを表示する |

| HTTP | URL | 内容 |
| --- | --- | --- |
| GET | / | 社員選択 |
| GET | /attendance?userId=1 | 打刻画面・社員別履歴 |
| POST | /attendance/punch | userId と type を受け取り打刻 |
| GET | /attendance/list | 全社員の勤怠一覧 |

出勤ボタンのHTMLから、POSTのController → Serviceのif文 → Repositoryのsave → DB → リダイレクト → GET表示まで、順番にコードを読んで説明できるようにしてください。

### ER図

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK
    }
    ATTENDANCE {
        bigint id PK
        bigint user_id FK
        date record_date
        timestamp check_in_time
        timestamp check_out_time
        timestamp break_start_time
        timestamp break_end_time
    }
    USERS ||--o{ ATTENDANCE : has
```

users.id と attendance.user_id が対応します。user_id と record_date の組み合わせは一意です。

## 6. 学生への課題

まず基本機能を動作確認し、チームで解決したい課題を決めてください。既存機能をそのまま提出するだけではなく、要件定義 → 設計 → 開発 → テストを行います。

- [追加開発の進め方・機能候補](docs/development-task.md)
- [基本機能の確認項目](docs/test-checklist.md)

講師向けのService単体テストは `./gradlew test`（Windows: `.\gradlew.bat test`）で実行できます。DB不要です。テストコードのMockitoはメイン機能の学習対象外です。
