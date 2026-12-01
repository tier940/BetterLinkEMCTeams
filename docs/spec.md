了解です。ここまでの壁打ちで確定した方針と、実際に確認したBLPC / ProjectETeams / ProjectE周辺の事実を分離しつつ、BLETの設計仕様としてまとめます。実装前提の設計書として読める形にします。

# BetterLinkEMCTeam（BLET）設計仕様

## 1. プロジェクト概要

**BetterLinkEMCTeam（BLET）** は、Minecraft 1.12.2環境において、[BetterLinkPartyClaim（BLPC）](https://github.com/GTModpackTeam/BetterLinkPartyClaim?utm_source=chatgpt.com) のPartyシステムと [ProjectE](https://github.com/sinkillerj/ProjectE?utm_source=chatgpt.com) のEMC / Knowledgeを統合するAddon Modとする。

また、[ProjectETeams](https://github.com/kurrycat2004/ProjectETeams?utm_source=chatgpt.com) の設計・挙動を参考にしつつ、FTBLib/FTB TeamsではなくBLPCをParty基盤として利用する。

ProjectEXについてはオプション連携として扱う。

BLETにはもう一つ重要な目的がある。

> **BLPC Public APIを利用したAddon ModのReference Implementationとなること。**

そのため、「動けばよい」ではなく、BLPC内部実装への依存を避け、他のAddon開発者が参考にできる構造を重視する。

---

# 2. 最重要設計原則

BLETでは以下を基本原則とする。

```text
既存APIで実現可能
        ↓
既存APIを使用

BLPC APIに不足
        ↓
BLPCへ汎用Public APIを追加

ProjectE APIだけでは不足
        ↓
最小限のMixin

ProjectEX連携で不足
        ↓
最小限のOptional Mixin

それでも保持する必要がある状態
        ↓
BLETが最小限だけ保持
```

つまり、

> **独自実装を作る前に、既存Modが提供しているAPI・データモデル・Capabilityを使い回せないか確認する。**

特に以下をBLETで再実装しない。

```text
Partyシステム       → BLPC
Party Role          → BLPC
Party Relationship  → BLPC
Player EMC          → ProjectE
EMC計算             → ProjectE
Item EMC value      → ProjectE
Knowledge API       → ProjectE
Transmutation       → ProjectE
```

BLETはこれらを結ぶ**Integration Layer**を中心とする。

---

# 3. Mod間の責任境界

全体構造は次のようにする。

```text
              BetterLinkPartyClaim
                      │
                Public API only
                      │
                      ▼
              BetterLinkEMCTeam
               /              \
              /                \
     ProjectE API          ProjectEX
         │               optional hook
         │                    │
         ▼                    ▼
 EMC / Knowledge       EMC Link etc.
```

### BLPC

BLPCをParty情報の**Single Source of Truth**とする。

BLPCが責任を持つものは、

```text
Party ID
Party membership
OWNER / ADMIN / MEMBER
ALLY / ENEMY
TrustLevel
Party lifecycle
Party permissions
Party UI
```

である。

BLETはこれらを複製しない。

### ProjectE

ProjectEをEMC/Knowledge機構の基盤とする。

可能な限り、

```text
IKnowledgeProvider
ProjectE Capability
既存EMC操作
既存Knowledge操作
既存同期機構
```

を利用する。

### BLET

BLETが担当するのは主として、

```text
BLPC Party
       ↕
ProjectE IKnowledgeProvider

Party単位のProjectE状態
Personal / Party のルーティング
ProjectEXとの接続
ProjectE既知問題の互換修正
BLPC Addons UI
```

となる。

---

# 4. BLPC側の実際のPartyモデル

BLPC `main` のPublic APIを確認した結果、Partyは安定したUUIDを持つ。

概念的には、

```text
Party
├─ partyId : UUID
├─ members
│   ├─ UUID → MEMBER
│   ├─ UUID → ADMIN
│   └─ UUID → OWNER
│
├─ allies
│   └─ Set<Party UUID>
│
└─ enemies
    └─ Set<Party UUID>
```

となっている。

特にBLETに重要なのが、

```text
IPartyProvider#getPartyId(UUID playerUUID)
```

である。

BLPC自身がこのIDについて、

**同じ実Partyに所属する全メンバーで同一となるstable identifierで、server-side storage keyとして利用可能**

という契約を持たせている。

したがってBLETのParty状態のキーにはこれを使用する。

```text
Player UUID
     │
     ▼
BLPC Public API
     │
     ▼
Stable Party UUID
     │
     ▼
Party ProjectE State
```

BLPC内部の `PartyManagerData` 等へBLETから直接アクセスする必要はない。

---

# 5. BLPC Role

Party Roleは、

```text
MEMBER
   <
ADMIN
   <
OWNER
```

である。

サーバーのMinecraft OPとは別物である。

BLPC `PartyRole`には既に、

```text
canInvite()
canKick()
canEditName()
canDisband()
canChangeRole()
toTrustLevel()
```

などが存在する。

したがってBLETでは、

```text
BLET_MEMBER
BLET_ADMIN
BLET_OWNER
```

のような独自Roleを作らない。

EMCに関する操作権限もBLPC Roleを基礎にする。

---

# 6. BLPC Trust / Party Relation

BLPCにはRoleとは別に、

```text
NONE
 <
ALLY
 <
MEMBER
 <
MODERATOR
 <
OWNER
```

という `TrustLevel` がある。

対応関係は、

```text
PartyRole.MEMBER
    → MEMBER

PartyRole.ADMIN
    → MODERATOR

PartyRole.OWNER
    → OWNER
```

となる。

別Partyとの関係では、

```text
ALLY Party
    → ALLY

ENEMY Party
    → absolute deny

その他
    → NONE
```

として解決できる。

ただし**BLET v1ではALLYをEMC共有に使用しない**。

---

# 7. 「Alliance」の正確な扱い

ここは壁打ち途中から修正した重要点。

BLPCには、

```text
Alliance
 ├ Party A
 ├ Party B
 └ Party C
```

のような独立したAlliance Entityは存在しない。

実際には、

```text
Party A
   │
  ALLY
   │
Party B
```

という**Party間Relationship**である。

したがってBLETに、

```text
Alliance EMC
```

という第三の口座を作る必要はない。

Party AとParty BがALLYになっても、

```text
Party A EMC
Party B EMC
```

は完全に独立したままとする。

ALLY / ENEMY変更でもEMC残高を変更しない。

---

# 8. ProjectEとの統合方法

ProjectETeamsの実装を調査した結果、ProjectEの `IKnowledgeProvider` が重要な境界になっている。

このProviderはKnowledgeだけではなく、

```text
EMC
Knowledge
Input / Locks
sync
```

などを扱う。

ProjectETeamsも独自EMCシステムを一から実装しているわけではなく、ProjectEのProviderモデルへTeam対応Providerを挟んでいる。

BLETでも同じ思想を採用する。

```text
              ProjectE
                  │
          IKnowledgeProvider
                  │
            BLET Provider
             /         \
            /           \
   Personal State     Party State
      ProjectE            │
                          │
                     BLPC Party ID
```

BLET独自の汎用EMC Frameworkを作る必要はない。

---

# 9. EMC数値型

ここも調査結果に合わせる。

Minecraft 1.12.2 ProjectEの対象APIではEMCを **`long`** として扱う。

したがってBLETもProjectEに合わせる。

```text
ProjectE
   long
     │
     ▼
BLET Party EMC
   long
```

Java signed `long` の最大値は、

```text
9,223,372,036,854,775,807
```

である。

当初検討したBLET独自 `BigInteger` EMCは採用しない。

理由は、

* ProjectE APIとの型差が発生する
* BLET独自変換処理が増える
* ProjectE側にlong制約が残るならBLETだけBigIntegerにしても完全解決しない
* 「既存APIを最大限利用する」というBLETの設計思想から外れる

ため。

もしProjectE自体のEMC上限が実際の問題になる場合は、**別途ProjectE互換修正として扱う**。

---

# 10. Personal EMCとParty EMC

PlayerのPersonal EMCはProjectEの所有物として維持する。

Party EMCはParty単位の共有状態とする。

```text
ProjectE

Alice Personal EMC
Bob   Personal EMC
Carol Personal EMC


BLET / ProjectE integration

Party A
    Party EMC

Party B
    Party EMC
```

Partyへ加入したからといってPersonal EMCを破壊・移動しない。

---

# 11. EMCに関する最重要Invariant

BLETでは次を明示的な仕様とする。

> **Party membership or relationship changes MUST NOT transfer, create, destroy, merge, split, or redistribute EMC.**

つまり、

```text
Join            EMC ±0
Leave           EMC ±0
Kick            EMC ±0
Role Change     EMC ±0
Owner Change    EMC ±0
ALLY             EMC ±0
ENEMY            EMC ±0
```

である。

これは荒らし・duplication対策として非常に重要。

---

# 12. Party参加時

例：

```text
参加前

Alice Personal EMC = 1,000,000
Party EMC          = 5,000,000
```

AliceがPartyへ参加しても、

```text
参加後

Alice Personal EMC = 1,000,000
Party EMC          = 5,000,000

Active EMC
    Personal → Party
```

となる。

つまり、

**資産移動ではなく参照先の変更**

として扱う。

Joinイベントを利用してEMCをコピーしたり合算したりしない。

---

# 13. Party脱退時

同様に、

```text
脱退前

Personal EMC = 1,000,000
Party EMC    = 5,000,000
Active       = Party
```

から、

```text
脱退後

Personal EMC = 1,000,000
Party EMC    = 5,000,000
Active       = Personal
```

となる。

Party EMCから脱退者へEMCを払い戻さない。

---

# 14. Kick

KickもLeaveと同一の資産ルール。

```text
Member kicked
      │
      ├ Personal EMC → 変更なし
      │
      └ Party EMC    → 変更なし
```

BLPC Public APIでは、

```text
PartyEvent.Post.MemberLeft
```

に `wasKicked()` があるため、Leave/Kick自体の識別は可能。

ただしEMC残高処理としては両者を区別する必要はない。

---

# 15. Party間移動

例えば、

```text
Party A
   ↓ leave
Alice
   ↓ join
Party B
```

となっても、

```text
Party A EMC → 変更なし
Alice EMC   → 変更なし
Party B EMC → 変更なし
```

とする。

これにより、

```text
Join
Leave
Join
Leave
...
```

を意図的に繰り返してもEMCを増減させられない。

---

# 16. EMCの直接Transfer

BLET独自の、

```text
Personal → Party
Party → Personal
```

残高移動APIを積極的には作らない。

特に、

```text
Party → Personal
```

を直接数値としてWithdrawする仕組みはv1では設けない方向が望ましい。

ProjectE自体がEMCとアイテムを変換するゲームシステムを持っているため、BLETが第二の送金システムを作る必要性が低い。

これも、

> 独自実装をなるべく作らない

という方針に一致する。

---

# 17. Party EMCの使用権限

BLET独自Roleは作らない。

BLPCの、

```text
MEMBER
ADMIN
OWNER
```

または必要に応じて `TrustLevel` を利用する。

v1では、

```text
Party member
     ↓
Party EMC利用対象
```

を基本にする。

必要ならBLPC Addons設定画面から、

```text
Party EMC minimum role
```

を設定できる設計は可能。

例えば、

```text
MEMBER+
ADMIN+
OWNER only
```

など。

ただし権限体系そのものはBLPC側を使用する。

---

# 18. Party EMCの荒らし対策

加入・脱退時の残高変動をゼロにしても、

```text
Party参加
 ↓
大量のParty EMCを使用
 ↓
アイテム化
 ↓
Party脱退
```

という荒らしは別問題として残る。

これはEMC移動問題ではなく**Party資産の使用権限問題**として扱う。

したがって、

```text
Membership
    ≠
EMC balance transfer
```

を維持した上で、BLPC Roleを利用した利用制御を行う。

必要であれば将来的に、

```text
最低Role
利用上限
Cooldown
Transaction audit
```

を追加できるが、v1で独自経済システムを過剰に構築しない。

---

# 19. Party解散

これはJoin/Leaveとは異なる。

Partyを消すと、

```text
Party UUID
    ↓
消滅

Party EMC
    ↓
所有主体がなくなる
```

ため、特別な処理が必要。

BLPCには、

```text
PartyEvent.Pre.Disbanded
```

があり、これは**Cancelable**である。

そのため安全な初期仕様として、

```text
Party EMC > 0
      ↓
Disband拒否
```

が有力。

例えば、

```text
Party EMC = 0
    → Disband OK

Party EMC > 0
    → Disband canceled
```

とすれば、

* 自動分配
* Ownerへの全額移動
* メンバー均等分配
* EMC消滅

という恣意的なルールをBLETで作らなくて済む。

この部分は最終仕様としてもう少し検討余地がある。

---

# 20. Knowledge

KnowledgeはEMCと完全に同一には扱わない。

ProjectETeamsでは、加入時に既存Personal KnowledgeをTeamへ取り込む動作がある。

ただしBLETでは、

```text
join / leave
      ↓
Knowledgeをどう扱うか
```

は独立した仕様として検討する。

特に、

```text
Personal Knowledge
Party Knowledge
Effective Knowledge
```

を区別する必要がある。

候補としては、

```text
Effective Knowledge
 =
Personal Knowledge
 ∪
Party Knowledge
```

という非破壊的なモデルがある。

これなら脱退時にParty Knowledgeへのアクセスだけ失わせることができる。

ただし、

* Party所属中に新しくLearnしたKnowledgeをどこへ保存するか
* Join時にPersonal KnowledgeをPartyへ寄贈するか
* Leave後にPartyで知ったKnowledgeをPersonalへ残すか

はまだ確定事項ではない。

**Knowledgeは今後詰める主要仕様の一つ。**

---

# 21. BLPC Party Events

現在のPublic APIでBLETに必要な主要イベントはかなり揃っている。

```text
PartyEvent

Pre
├─ Created
└─ Disbanded
     ↑ Cancelable

Post
├─ Created
├─ Disbanded
├─ MemberJoined
├─ MemberLeft
└─ RoleChanged
```

これによりBLETは、

```text
Party作成
Party解散
Join
Leave
Kick
Role変更
```

をBLPC内部実装へアクセスせず検知できる。

---

# 22. BLPC Public API使用ルール

BLETからBLPCへの依存については強いルールを設定する。

```text
BLET
 │
 │ ONLY
 ▼
com.github.gtexpert.blpc.api.*
```

を原則とする。

禁止：

```text
BLET
 ↓
BLPC common.*
BLPC internal implementation
BLPC PartyManagerData
BLPC private persistence
BLPC internal GUI
```

そして、

> BLETを作っていてBLPC内部クラスが必要になった場合、まず「Addon一般に必要な機能ではないか」を判断する。

汎用的なら、

```text
BLPC Public API追加
        ↓
BLETから利用
```

とする。

BLPCに対するMixinで回避しない。

---

# 23. 現在確認できているBLPC Public API

BLETから既に利用可能なのは少なくとも、

```text
getPartyId(playerUUID)

getEffectiveParty(playerUUID)

getPartyMembers(playerUUID)

getRole(playerUUID)

areInSameParty(A, B)

findByName()

allPartyNames()

pendingInvitesFor()
```

など。

Party objectから、

```text
getPartyId()
getMembers()
getMemberUUIDs()
getRole()
getOwner()
isMember()

getAllies()
isAlly()

getEnemies()
isEnemy()

getEffectiveTrustLevel()
```

等も利用可能。

したがってBLETの基本実装に必要なParty情報の大部分は既にPublic API化されている。

---

# 24. BLPC APIで将来追加候補

現状確認した範囲では、Party間の、

```text
ALLY
ENEMY
NONE
```

変更に対するPublic lifecycle eventが不足している。

将来BLETがALLYをProjectE権限へ利用する場合、

```text
PartyRelationChangedEvent
```

のような汎用Public API追加をBLPC側で検討する。

ただしBLET v1ではALLY/ENEMYをEMCに影響させないため、必須ではない。

---

# 25. ProjectEX

ProjectEXはOptional Integrationとする。

基本原則は、

> ProjectEX自身が持っているPlayer ownershipを壊さない。

例えばPersonal EMC Link等がPlayer UUIDを所有者として保存している場合、

```text
ProjectEX block
 owner = Alice UUID
       │
       ▼
BLET
       │
       ▼
BLPC Public API
 getPartyId(Alice)
       │
       ▼
Active EMC account
```

というruntime resolutionを行う。

ProjectEX側のNBTを、

```text
Alice UUID → Party UUID
```

へ書き換える方式は避ける。

そうすればAliceがPartyから脱退した場合も、

```text
Alice UUID
   ↓
現在Partyなし
   ↓
Personal EMC
```

へ自然に戻せる。

---

# 26. ProjectEXへのMixin

ProjectETeamsにもProjectEX向けMixinが存在することを確認している。

Personal EMC Link等では単純なProjectE Provider差し替えだけでは十分でないケースがある。

そのため、

```text
ProjectEX installed
       ↓
BLET ProjectEX module enabled
       ↓
Optional Mixins
```

を許容する。

ただしProjectEXはFTB側のARRプロジェクトであるため、BLETを一般的なProjectEX Bugfix Modにはしない。

**BLETとの相互運用に必要な修正だけ**に限定する。

---

# 27. ProjectEへのMixin / Bugfix

ProjectEについては方針が異なる。

既知の1.12.2 Issueについて、

```text
Upstream GitHub Issue
       ↓
再現確認
       ↓
対象バージョン確認
       ↓
BLETとの関連性確認
       ↓
Mixin patch
```

という形で修正可能とする。

ただしIntegration用MixinとBugfix用Mixinを明確に分離する。

概念的には、

```text
mixin/
├─ integration/
│   ├─ ProjectE...
│   └─ ProjectEX...
│
└─ fixes/
    ├─ IssueXXXX...
    └─ IssueYYYY...
```

とする。

---

# 28. Bugfixのトレーサビリティ

ProjectE bugfixは必ずUpstream Issueへ紐付ける。

README等に、

| Issue          | 内容   | BLET     |
| -------------- | ---- | -------- |
| ProjectE #xxxx | ○○問題 | Fixed    |
| ProjectE #yyyy | ○○問題 | Optional |

のように記録できる。

また各Patchは可能なら個別に無効化可能とし、他Coremod/Mixin Modとの競合時に回避できるようにする。

---

# 29. BLETが保持する独自データ

「独自実装をしない」と「一切データを持たない」は別。

ProjectETeamsもTeam単位のEMC/Knowledge状態を独自保存している。

BLETにも、

```text
Party UUID
      │
      └ ProjectE Party State
           ├ EMC
           └ Knowledge
```

という**最小限のParty状態保存**は必要になる可能性が高い。

ただしこれは、

```text
独自EMC engine
```

ではなく、

```text
ProjectE IKnowledgeProvider用のParty backing state
```

として扱う。

EMC計算ロジックなどを再実装するものではない。

---

# 30. BLPC Addons UI

BLET設定はBLPCの、

```text
IntegrationPanelRegistry
```

を利用する。

つまりBLPC Party画面の、

```text
Party
 └─ Addons
      └─ BetterLinkEMCTeam
```

として統合する。

BLET独自のParty管理GUIを作らない。

ここもReference Addonとして重要で、BLPCが用意したAddon拡張ポイントの実例になる。

---

# 31. Module構成

BLPCにはAddonでも利用可能なModule Frameworkがある。

BLET自身もこれを利用する候補とする。

概念的には、

```text
BLET
├─ Core
├─ ProjectE
└─ ProjectEX
```

とする。

BLPCの仕様上、独自 `containerID` を使用する場合は**exactly one core module**が必要なので、

```text
BLET Core
    coreModule = true

ProjectE
    normal module

ProjectEX
    optional module
```

という構造が自然。

これによりBLET自身がBLPC Module Frameworkの使用例にもなる。

---

# 32. 推奨パッケージ責任分離

具体的なクラス名は実装時に決めるとして、責任は概ね、

```text
blet
│
├─ api
│   └─ BLETが外部Addonへ公開する必要があるものだけ
│
├─ common
│   └─ 共通処理
│
├─ integration
│   ├─ blpc
│   ├─ projecte
│   └─ projectex
│
├─ data
│   └─ 最小限のParty ProjectE state
│
├─ modules
│   ├─ core
│   ├─ projecte
│   └─ projectex
│
├─ mixin
│   ├─ integration
│   └─ fixes
│
└─ client
    └─ BLPC Addons UI
```

程度に分ける。

重要なのはディレクトリ名そのものより、

**API / integration / persistence / patchを混在させない**

こと。

---

# 33. BLETをReference Addonにするための追加ルール

BLETのコードを見るだけで、

```text
BLPC Partyを取得する方法

Party IDを取得する方法

Party Roleを確認する方法

Party Eventを購読する方法

Addon設定画面を追加する方法

BLPC Moduleを作る方法
```

が分かる状態を目指す。

つまり、

```text
BLPC
 = API提供側のお手本

BLET
 = API利用側のお手本
```

という関係。

そのためBLPC internalへのショートカットは、BLETでは特に避ける。

---

# 34. 現時点での確定EMC仕様

かなり固まってきたので、EMC部分だけまとめるとこうなる。

```text
┌───────────────────────────────┐
│          Player Alice         │
│                               │
│ Personal EMC                  │
│ → ProjectE管理                │
└──────────────┬────────────────┘
               │
               │ BLPC membership
               ▼
┌───────────────────────────────┐
│           Party A             │
│                               │
│ Stable Party UUID             │
│ OWNER / ADMIN / MEMBER        │
│                               │
│ Party EMC                     │
│ → ProjectE Provider互換       │
└───────────────────────────────┘
```

所属していなければ、

```text
ProjectE operation
      ↓
Personal EMC
```

Party所属中で共有EMC有効なら、

```text
ProjectE operation
      ↓
BLPC getPartyId(player)
      ↓
Party ProjectE Provider
      ↓
Party EMC
```

となる。

そして、

```text
JOIN
LEAVE
KICK
ROLE CHANGE
OWNER CHANGE
ALLY
ENEMY
```

では**残高を一切操作しない**。

これはBLET EMC設計の中心原則にしてよいと思います。

---

# 35. 現時点で未確定の仕様

実装開始前に残っている大きな論点は4つです。

1つ目が**Knowledge**。

```text
Join時のPersonal Knowledge
Party所属中にLearnしたKnowledge
Leave後のKnowledge
```

を決める必要がある。

2つ目が**Party Disband**。

現状は、

```text
Party EMC > 0
    → Disband拒否
```

が安全な第一候補。

3つ目が**ProjectEXの正確な1.12.2実装へのHookポイント**。

Personal EMC Link / Power Flowerなどを対象バージョンのソースでさらに詰める必要がある。

4つ目が**Party EMC消費権限**。

```text
MEMBER+
ADMIN+
OWNER
```

のどこをデフォルトにするか。

ただしこれは独自Roleを作る話ではなく、BLPC Roleのどこを境界にするかだけです。

---

## 最終的な設計思想

BLETを一文で表すなら、

> **BLPCをPartyのSingle Source of Truth、ProjectEをEMC/KnowledgeのSingle Source of Behaviorとして、その間を最小限のProvider/Resolverで接続するAddon。**

です。

```text
       BLPC
        │
 Party identity
 membership
 role / trust
 events
        │
        ▼
      BLET
        │
  routing / bridge
        │
        ▼
    ProjectE
        │
 EMC / Knowledge
 Transmutation
 existing mechanics
```

そして外部互換性だけ、

```text
BLET
 └── ProjectEX
       └── minimal optional Mixins
```

を追加する。

この方針なら、ProjectETeamsで実績のある考え方を引き継ぎつつ、**FTBLib依存をBLPC Public APIへ置き換え、BLET独自実装を必要最小限まで削れる**と思います。

次の設計フェーズでは、まず未確定の中でも影響が大きい **Knowledgeの仕様をProjectETeams/ProjectE 1.12.2の実装と照らして確定**させ、その後にParty Disbandを決める順番がよさそうです。
