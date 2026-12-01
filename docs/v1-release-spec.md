# BLET v1: 実装仕様と再開手順

この文書を v1 の実装・リリース判定に使う。`docs/spec.md` は設計の背景と候補案。
未完了の項目を推測で完了扱いにしない。作業後は下の進捗表に差分と検証結果を残す。

## 対象と責任分担

- Minecraft 1.12.2 / Forge。対象バージョンは `gradle/libs.versions.toml` に従う。専用サーバーに複数プレイヤーが同時接続する前提で、統合サーバーでも動かす。
- 作業先は `/mnt/data/git/BetterLinkEMCTeams` (BLET) と `/mnt/data/git/BetterLinkPartyClaim` (BLPC)。参照先は `/mnt/data/git/ModularUI` と `/mnt/data/git/ProjectETeams_remote`。
- BLPC は所属、パーティ UUID、役職、イベント、クライアントの所属情報を管理する。汎用の不具合は BLPC 側で修正し、リリース後に BLET の依存バージョンを上げる。BLET 固有の条件は BLPC に入れない。
- ProjectE は変換・個人データの互換性を担う。BLET は共有残高・共有 Knowledge・設定をパーティ UUID にひも付ける。ProjectEX は任意依存として維持する。

## v1 の動作

- 個人 EMC と共有 EMC は別口座。加入・脱退・追放・役職変更・共有切り替えで残高を移さない。共有が有効な所属パーティだけ ProjectE の参照先を共有残高に切り替える。新しい共有残高は 0。独自の入出金メッセージは設けない。
- 共有残高は非負の `long`。変換に失敗したら、残高とアイテムをどちらも変えない。サーバーで現在の所属と設定を解決し、パーティ残高の変更を保存対象にする。既存 ProjectE の個人データは読み続ける。未リリースの旧 BLET 保存形式との互換性は不要。
- 設定の更新はサーバーのメインスレッドで、送信者が対象パーティの OWNER/ADMIN であること、対象メンバーが現在も所属することを確認する。共有 EMC の操作は入金・消費ごとの信頼設定に従う。拒否はアイテムや EMC を変更する前に判定する。
- 個人 Knowledge は常に使える。v1 の採用案では、加入時に既存の個人 Knowledge をコピーしない。加入後に自分で学んだものは個人に残し、共有が許可されていればパーティにも記録する。共有分は有効時だけ個人分と合わせて表示する。脱退時は共有分へのアクセスだけを失う。
- 解散時に共有 EMC が残っていれば BLET が拒否する。BLPC の GUI・公開 API・BetterQuesting の解散経路を確認し、拒否時は所属・claim・連携状態を変更せず、成功後に一度だけ解散後イベントを発行する。リンク済み BetterQuesting パーティの解散では、元の BLPC パーティからも対象メンバーを外し、空になる元パーティは削除する。削除対象の元パーティに共有 EMC がある場合も拒否し、成功時のみ BLET の空のパーティデータを片付ける。
- UI は BLPC `ClientPartyCache.getPartyByPlayer` と既存のメンバー一覧を使う。残高・設定は同じパーティの接続者にだけ送る。設定変更はサーバーの応答で表示を確定し、脱退・切断後に古いパーティの値を表示しない。

## 作業順と進捗

| 状態 | 作業 | 主な入口 |
| --- | --- | --- |
| 実装済み | 自動入金・独自入出金を除去（既存の同期・設定パケット ID を維持）。BLET の Gradle ビルド通過 | `CoreModule`, `EmcAction`, `BLETNetwork` |
| 実装済み | サーバースレッドで設定を更新し、所属・役職・対象メンバーを検証。認可と入金・消費の独立設定の回帰テスト 2 件通過 | `ShareSettingAction`, `PartyEmcManager` |
| 実装済み | `MapStorage` の読み戻し用コンストラクターを追加し、共有残高の変更を保存対象にする。ディスクへの保存・再読み込みの回帰テスト通過 | `PartyEmcManager`, `PartyEmcState` |
| 実装済み | GUI・公開 API・管理コマンド・BetterQuesting を事前拒否と成功後イベントの共通処理に接続。リンク済みパーティの拒否時と、成功後の元の所属の保存・再読み込みを回帰テストで確認。公開済み BLPC `0.19.0-beta` を必須とし、解散イベントの API を直接使用する | BLPC の `PartyAction`, `DefaultPartyProvider`, `BQuPartyProvider`, `NetPartyActionMixin`、BLET の `PartyEventListener` |
| 実装済み | ProjectE と同じ保存キーに対応した capability を接続。現在の所属・共有設定に合わせて参照先を切り替え、変換卓で権限・残高・オーバーフローを確認する | `PartyKnowledgeListener`, `SplitKnowledgeProvider`, `mixins.blet.projecte.json` |
| 実装済み | 個人と共有 Knowledge を別々に保持・保存し、共有有効時に表示を合成。ProjectEX の EMC Link と Power Flower を接続し、所有者がオフラインのときも現在の設定を参照する | `PartyEmcState`, `SplitKnowledgeProvider`, `OfflineKnowledgeProviderMixin`, `TileLinkMixin`, `TilePowerFlowerMixin` |
| 実装済み | 現在のパーティのみにサーバー確定値を送り、所属と一致するキャッシュを UI に表示。アドオンガイドの実例を実 API に合わせた | `BLETPartyPanel`, `BLETRolePanel`, `PartyEventListener`, `BLETNetwork`, `docs/ADDON_DEV_GUIDE.md` |

両リポジトリで `./gradlew spotlessApply build` が通過（BLET 4 件、BLPC 2 件のテスト）。修正版 BLPC のローカル開発用 JAR に一時差し替えた BLET の `build` も通過。Minecraft の起動とゲーム内検証は未実施。

再開時は両リポジトリで `git status --short` と `git diff HEAD`、`git diff --cached` を確認する。
着手前から BLET にはステージ済みの `docs/ADDON_DEV_GUIDE.md` と、ステージ追加・作業ツリー削除の `MixinUtil.java` がある。これらは復元・ステージ解除しない。

## リリースの合格条件

1. 2 人で専用サーバーに入り、加入・脱退・追放・共有切り替えの前後で個人・共有残高がそれぞれ変わらない。個人側へ戻すと元の残高・Knowledge を使える。
2. OWNER/ADMIN は空の新規パーティでも設定を変更できる。権限のない操作はサーバーが拒否し、アイテム・残高・設定は変化しない。パーティ外に残高・設定を同期しない。
3. 変換卓で入金・消費し、保存してサーバーを再起動すると、残高・Knowledge・設定が一致する。既存の ProjectE 個人データも読み込めることを確認する。
4. 残高ありの解散は GUI・公開 API・BetterQuesting で拒否する。残高ゼロの解散は成功し、解散後イベントを重複発行しない。
5. ProjectEX ありで EMC Link と Power Flower をオンライン・オフライン双方で確認する。ProjectEX なしでも起動する。
6. 両リポジトリで Gradle ビルドと追加の回帰チェックを通す。`scripts/test_no_error_reports.sh` はサーバー起動の確認のみ。ゲーム内の結果は別に記録する。
