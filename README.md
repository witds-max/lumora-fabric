# Lumora (Fabric)

Mod Fabric **server-side** untuk Minecraft **1.21.11**: menu GUI pemain, rank, key, `/bukulist`, `/von`,
ClearLag dengan hitung mundur, pesan join/leave kustom, **format chat dengan prefix rank**, dan
**fitur ala Essentials** (spawn, home, warp, back, tpa) dalam satu jar. Ditulis ulang dari nol sebagai mod Fabric
berdasarkan daftar fitur plugin Lumora, jadi tidak perlu mod di sisi klien.

> Status: kode ditulis tanpa bisa dikompilasi (lingkungan penulis tidak punya akses ke Maven Fabric).
> Push ke GitHub, lihat tab **Actions**; kalau ada error kompilasi, salin log-nya dan perbaiki.

## Fitur

| Perintah | Fungsi | Izin (LuckPerms) |
|---|---|---|
| `/bukatab` (alias `/pemain`, `/players`) | Menu pemain online (kepala + rank). Staff bisa klik pemain untuk menu aksi | semua pemain; aksi: `lumora.staff` |
| `/bukulist [halaman]` | Daftar semua pemain yang pernah join | `lumora.staff` |
| `/von` | Night vision hidup/mati | `lumora.nightvision` (bawaan: semua) |
| `/lumora reload` | Muat ulang config | `lumora.admin` |
| `/lumora rank list\|add\|edit\|remove\|default` | Kelola rank (tersimpan ke config) | `lumora.admin` |
| `/lumora key list\|add\|edit\|remove` | Kelola daftar key | `lumora.admin` |

### Fitur ala Essentials (pengganti EssentialsX / Chat / Spawn)

| Perintah | Fungsi | Izin (bawaan) |
|---|---|---|
| `/spawn`, `/setspawn` | Pergi ke spawn / atur spawn | `lumora.spawn` (semua) / `lumora.admin` |
| `/sethome [nama]`, `/home [nama]`, `/delhome <nama>`, `/homes` | Home pribadi (batas `max_homes`, bebas batas: `lumora.home.unlimited`) | `lumora.home` (semua) |
| `/warp <nama>`, `/warps`, `/setwarp <nama>`, `/delwarp <nama>` | Warp server | lihat/pakai: `lumora.warp` (semua); atur: `lumora.admin` |
| `/back` | Kembali ke lokasi sebelum teleport terakhir | `lumora.back` (semua) |
| `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny` | Permintaan teleport antar pemain | `lumora.tpa` (semua) |

Pemain baru otomatis diteleport ke spawn (matikan: `spawn_on_first_join: false`).
Data spawn/home/warp disimpan di `config/lumora-data.json`.

### Chat

Chat diformat jadi `<rank> <nama>: <pesan>` (atur `chat_format` dan `chat_message_color`).
Pemain dengan izin `lumora.chat.color` boleh memakai kode warna `&` di chat.
Matikan dengan `features.chat: false`. Catatan: pesan dikirim ulang oleh server, jadi tidak bertanda tangan (chat signing).

Menu aksi player: Teleport, Seen, Inventory (hanya lihat), Spawn, Rank, Beri Key (`lumora.admin`), Ban (`lumora.ban`, dengan konfirmasi).

Izin tanpa LuckPerms jatuh ke level OP: `lumora.staff` / `lumora.admin` = level 2, `lumora.ban` = level 3.

## Kebutuhan server

- Fabric Loader + **Fabric API** (Minecraft 1.21.11), Java 21
- **LuckPerms (Fabric)**: untuk rank & izin. Rank dibaca dari node `group.<nama>`
- Tidak perlu EssentialsX / mod Essentials lain: `/spawn`, `/home`, `/warp`, `/back`, `/tpa` sudah ada di Lumora.
  (Jangan dipasang bersamaan dengan mod lain yang punya command sama, supaya tidak bentrok.)
- Opsional: mod crate/key milik kamu, lalu atur `key_give_command` di config

## Build

```bash
./gradlew build
# hasil: build/libs/lumora-fabric-1.0.0.jar
```

Atau push ke GitHub: workflow `.github/workflows/build.yml` membangun jar otomatis
(unduh dari **Actions > build > Artifacts**).

Kalau versi Minecraft/Fabric berubah, sesuaikan `gradle.properties`
(cek https://fabricmc.net/develop).

## Config

`config/lumora.json` dibuat otomatis saat pertama jalan. Teks mendukung kode warna `&a`, `&l`, `&r` dan hex `&#55ccff`.

Placeholder command: `{player}` `{uuid}` `{group}` `{staff}` `{crate}` `{amount}` `{time}` `{count}` `{server}`.

- `rank_set_command` bawaan: `lp user {uuid} parent set {group}`
- `key_give_command` bawaan: `give {player} minecraft:tripwire_hook {amount}` (ganti dengan command crate kamu)
- `spawn_command` bawaan: `execute as {player} run spawn` (memakai `/spawn` bawaan Lumora)
- `clearlag`: interval, waktu peringatan chat/title, suara, daftar dimensi yang dikecualikan

Data pemain untuk `/bukulist` ada di `config/lumora-players.json`.

## Struktur

```
src/main/java/id/lumora/
  LumoraMod.java        entrypoint & event
  LumoraConfig.java     config JSON
  ClearLag.java         hitung mundur & hapus item
  ChatFormat.java       format chat dengan prefix rank
  DataStore.java, Loc.java   spawn, home, warp
  Ranks.java            rank dari node group.*
  PlayerStore.java      daftar pemain yang pernah join
  command/              /bukatab /bukulist /von /lumora + EssentialsCommands
  menu/                 GUI chest server-side
  mixin/PlayerListMixin sembunyikan pesan join/leave vanilla
  util/                 format warna, console, helper
```

## Lisensi

MIT (lihat `LICENSE`). Ganti nama pemegang hak cipta sesuai kebutuhanmu.
