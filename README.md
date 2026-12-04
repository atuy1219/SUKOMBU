# 酢昆布 (SUKOMBU)

**ScombZ 非公式 3rd パーティークライアント**

## ✨ 主な特徴

### 🎨 Material 3 Design

Material 3を採用。
~~完全な自己満。~~
### 📱 課題ウィジェット

ホーム画面に設置できる課題ウィジェット。
アプリを開かなくても、直近の締め切り課題を確認できます。
### 🏫 単位数の表示

授業詳細画面にて、その科目の単位数を表示。
公式APIに含まれているのに、公式が使用していない原因は不明。
### 掲示板

お知らせ画面から掲示物を表示し、検索・新着・お気に入りを管理できます（公式APIとの実機互換性は未検証）。
### 🚀 公式API利用

スクレイピングではなく、公式アプリと同じAPIを~~勝手に~~使用して通信を行っています。

### 🎉 Chromeカスタムタブの使用

Chromeカスタムタブを使用することで気づかないうちにChromeのタブが大量に開いている問題を解決します。

### 🛠️ 公式アプリのバグを修正

公式アプリで放置されているバグを修正しました。<br>
・通知がこない<br>
・お知らせを押すと
{ "status": "query Information failed" }
が表示されることがある

## 📥 インストール方法

<a href="https://github.com/atuy1219/SUKOMBU/releases">
<img src="https://user-images.githubusercontent.com/69304392/148696068-0cfea65d-b18f-4685-82b5-329a330b1c0d.png"
alt="Download from GitHub releases" align="center" height="80" /></a>

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/atuy1219/SUKOMBU/">
<img src="https://github.com/ImranR98/Obtainium/blob/main/assets/graphics/badge_obtainium.png"
alt="Get it on Obtainium" align="center" height="54" /></a>

自動更新してくれる<a href="https://github.com/ImranR98/Obtainium">Obtanium</a>を用いてインストールすることを推奨します。

## 📖 API資料

- [ScombZ Mobile API仕様](SCOMBZ_API.md)：SUKOMBUで未使用のAPIも含む非公式リファレンス
- [公式アプリ3.8.0の調査記録](docs/SCOMBAPP_3_8_0.md)：解析対象、確認根拠、関連Web通信と外部SDKの範囲
- [公式アプリ4.0.1の調査記録](docs/SCOMBAPP_4_0_1.md)：掲示板の追加と互換性調査

アプリから確認した通信仕様の記録です。大学が公開・サポートする正式なAPI仕様ではありません。

## ⚠️ 免責事項

* 本アプリは個人によって開発された**非公式**アプリです。芝浦工業大学およびScombZ、ScombApp公式とは一切関係ありません。
* 本アプリを利用したことによる不利益や損害について、開発者は一切の責任を負いません。
* 大学側の仕様変更により、予告なく利用できなくなる可能性があります。
