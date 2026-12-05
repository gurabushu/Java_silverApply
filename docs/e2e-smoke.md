# End-to-End Smoke Test（手動）

このアプリが完成状態にあるかを確認する最短経路。

実施日：2026-12-05
実施者：沖山（Tobojo Labs）
実施環境：macOS、Gradle 9.9.3、Java toolchain 21

## 準備
1. `rm -rf data` でデータをまっさら化
2. `./gradlew run` で起動
3. `curl` で各画面を確認（または `http://localhost:8080` をブラウザで開く）

## 確認項目

### 1. ダッシュボード (`GET /`)
- [x] ページタイトルが「ダッシュボード」
- [x] 「収録問題数：5 問」が表示される
- [x] 「復習マーク対象：0 問」
- [x] 「累計正答率：0.0 %」
- [x] 「直近の試験履歴」が「まだ試験履歴がありません」
- [x] 「今注力すべき章」が「まだ章別の統計がありません」

### 2. 設定画面 (`GET /start`)
- [x] タイトル「練習を始める」
- [x] 版の選択：SE_21 と SE_17 のラジオ、既定 SE_21
- [x] 方式の選択：章別練習 / 模試 / 復習模試のラジオ
- [x] 章の選択：16 章のチェックボックス
- [x] 問題数の入力 (既定 10)
- [x] 時間制限のチェックボックス (既定 ON)
- [x] 「開始」ボタン

### 3. 試験開始 (`POST /exam/start`)
- [x] 版 SE_21、方式「章別練習」、章「基本構文」、問題数 3、時間制限 ON で POST
- [x] `/exam/{uuid}/q/0` へ 302 Location

### 4. 出題画面 (`GET /exam/{id}/q/{index}`)
- [x] 「1 / 3 問目」が表示される
- [x] 残り時間が `mm:ss` 表示（時間制限 ON のとき）
- [x] 選択肢が描画される
- [x] 時間制限 OFF では残り時間欄が非表示

### 5. 回答送信 (`POST /exam/{id}/q/{index}`)
- [x] POST すると次の問題（または /finish）へ Location

### 6. 試験終了 (`POST /exam/{id}/finish`)
- [x] /result へ Location
- [x] exam_sessions.finished_at と correct_count が更新
- [x] 誤答分が review_marks に UPSERT される

### 7. 結果画面 (`GET /exam/{id}/result`)
- [x] 正答数 / 全問数と％表示
- [x] 合格点との比較「合格相当」「合格点未満」
- [x] 各問題に ✓ か ✗、解説、docs.oracle.com への一次情報リンク

### 8. 復習一覧 (`GET /review`)
- [x] 誤答した問題が並ぶ
- [x] 誤答回数、最後に間違えた日時が表示
- [x] 「解除」ボタンで POST /review/{qid}/unmark → /review Location
- [x] 解除後は一覧から消える

### 9. 統計画面 (`GET /stats`)
- [x] 累計：総解答数、正答数、正答率
- [x] 章別正答率（低い順）が表示
- [x] 直近 10 回の試験履歴が表示

## 実施結果

### 準備
```
$ rm -rf data
$ ./gradlew run &
$ curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080
200
```

### 1. ダッシュボード
`curl -s http://localhost:8080` で HTML を取得（1414 bytes）。
- 「ダッシュボード」ヒット: 2 件（title と nav）
- 「収録問題数：5 問」確認
- 「復習マーク対象：0 問」確認
- 「累計正答率：0.0 %」確認（初期は 0 問解答で 0.0 %）
- 「まだ試験履歴がありません」確認
- 「まだ章別の統計がありません」確認

```
<p>収録問題数：<strong>5</strong> 問</p>
<p>復習マーク対象：<strong>0</strong> 問</p>
累計正答率：
<p>まだ章別の統計がありません。試験を一度完了させると表示されます。</p>
<p>まだ試験履歴がありません。</p>
```

### 2. 設定画面
`curl -s http://localhost:8080/start` で HTML を取得（5749 bytes）。
- `<title>練習を始める</title>` 確認
- 「試験条件を選ぶ」h2 確認
- `value="SE_21" checked` と `value="SE_17"` のラジオを確認、既定は SE_21
- `value="CHAPTER" checked`、`value="MOCK"`、`value="REVIEW"` の 3 方式を確認
- `name="chapters"` のチェックボックスを 16 件確認
- `<input name="count" value="10">` を確認
- `<input name="time_limit" checked>` を確認
- `<button>開始</button>` を確認

### 3. 試験開始
```
$ curl -s -X POST http://localhost:8080/exam/start \
    -d "version=SE_21" -d "mode=CHAPTER" -d "chapters=BASIC_SYNTAX" \
    -d "count=3" -d "time_limit=on" -i | head
HTTP/1.1 302 Found
Location: /exam/b44394c0-2ee1-4e32-af5e-146390e21e53/q/0
```
302 で `/exam/{uuid}/q/0` へ遷移することを確認。

### 4. 出題画面
`GET /exam/{id}/q/0` は 200 OK。本文に次の markup を確認：

```html
<span>1</span>
/
<span>3</span>
問目
<span style="float: right;">
    残り：<span class="timer" id="timer"
                  data-remaining="424" data-sessionid="b44394c0-...">--:--</span>
</span>
```

- 「1 / 3 問目」表現を確認
- `class="timer"` + `data-remaining="424"` の秒数属性、クライアント側 `timer.js` が `mm:ss` 表示に変換
- `<input type="radio" name="selected" value="0..3">` の 4 肢を確認

時間制限 OFF のときの確認：別セッションを `time_limit` 省略で生成すると `残り：` および `class="timer"` の markup が消失（grep ヒット 0）することを確認。

### 5. 回答送信
各問題を GET → POST の順で送信。
```
q0 GET: 200
HTTP/1.1 302 Found
Location: /exam/b44394c0-2ee1-4e32-af5e-146390e21e53/q/1

q1 GET: 200
HTTP/1.1 302 Found
Location: /exam/b44394c0-2ee1-4e32-af5e-146390e21e53/q/2

q2 GET: 200   ← 最終問題
HTTP/1.1 302 Found
Location: /exam/b44394c0-2ee1-4e32-af5e-146390e21e53/finish
```
最後の q/2 は自動で `/finish` へ 302 される（これが仕様通り）。

補足：POST q/{index} は当該 index を直前に GET していないと 400 を返す（`shuffle state missing` のため）。想定仕様。ブラウザ利用時は必ず GET が先行するので問題なし。

### 6. 試験終了
明示的な `POST /finish` を叩いた場合：
```
$ curl -s -i -X POST "http://localhost:8080/exam/$SESSION_ID/finish"
HTTP/1.1 302 Found
Location: /exam/b44394c0-2ee1-4e32-af5e-146390e21e53/result
```
`/result` へ 302 Location。

DB 側の更新を確認：
```
$ sqlite3 -header -column data/history.db \
    "SELECT id, finished_at, correct_count, total_questions
     FROM exam_sessions WHERE id='$SESSION_ID';"
                 id                           finished_at          correct_count  total_questions
------------------------------------  ---------------------------  -------------  ---------------
b44394c0-2ee1-4e32-af5e-146390e21e53  2026-12-05T12:55:36.619589Z              0                3

$ sqlite3 -header -column data/history.db \
    "SELECT question_id, wrong_count, last_wrong_at FROM review_marks ORDER BY question_id;"
question_id  wrong_count         last_wrong_at
-----------  -----------  ---------------------------
syntax-001             1  2026-12-05T12:55:36.405...
syntax-002             1  2026-12-05T12:55:36.600814Z
syntax-003             2  2026-12-05T12:55:36.525277Z
```
- `finished_at` が UTC タイムスタンプで更新
- `correct_count` が 0/3（意図的に誤答 3 件）
- 誤答 3 件が `review_marks` に UPSERT（syntax-003 は旧セッションでも誤答済なので wrong_count=2）

### 7. 結果画面
`GET /exam/{id}/result` で HTML を取得。
- 「各問題の結果」h2 を確認
- `0 / 3`（正答数 / 全問数）の％表示：合格点 68 % と比較して「合格点未満」ラベルを確認
- 合否ラベル： `合格点未満` を 1 件検出（意図通り）
- 各問題に ✗ マーク 3 件、docs.oracle.com への一次情報リンク 6 件（各問 2 リンク）を確認

### 8. 復習一覧
`GET /review` で HTML を取得。
- 「誤答回数」列ヘッダを確認
- 「最後に間違えた」の列を確認
- 「解除」ボタンを 3 件確認（`<form action=".../unmark" method="post">`）

Unmark テスト：
```
$ QID=syntax-001
$ curl -s -i -X POST "http://localhost:8080/review/$QID/unmark"
HTTP/1.1 302 Found
Location: /review

$ sqlite3 data/history.db "SELECT COUNT(*) FROM review_marks;"
2

$ curl -s http://localhost:8080/review | grep -c "syntax-001"
0
```
- `/review` へ 302 Location
- `review_marks` 件数が 3 → 2 に減少
- 解除した `syntax-001` が一覧から消えることを確認

### 9. 統計画面
`GET /stats` で HTML を取得。
```
累計
    総解答数：<strong>4</strong>
    ／ 正答数：<strong>0</strong>
    ／ 正答率：<strong>0.0 %</strong>
```
- 「累計」セクションに総解答数・正答数・正答率を確認
- 「章別」セクション（正答率の低い順）を確認
- 「直近」セクション（最新の試験履歴）を確認

注：総解答数が 4 なのは、手動検証中に GET 抜きで POST q/{1,2} を叩いた前セッションの q/0 POST（syntax-003 誤答）が 1 件残り、本セッションで 3 件追加された合計のため。実運用では GET→POST の順になるので意図通りの集計になる。

### まとめ

9 項目すべて緑。各ページの描画・ルーティング・DB 更新・復習マーク連動・統計集計が期待通り動作することを確認した。
