# Як влаштований клієнт Nightclub Story

Нотатки з розбору декомпільованого коду (`decoded_v3/smali`). Мета — розуміти
правила рушія **до** того, як вони проявляться крешем, а не після. Усе нижче
перевірено на реальному пристрої.

## Пастки одиниць вимірювання (коштували найбільше часу)

| Що | Одиниця | Чому це важливо |
|---|---|---|
| `Board.width` / `Board.height` | **пікселі**, не клітинки | `fillPathMapAndCellMap()` ділить їх на 120. Передали 20 замість 2400 — борд став «0 клітинок»: розміщення скрізь відхилялось, камера не рухалась, `setupDanceTileCells()` падав на null-масиві |
| заголовок `serializedGroundTiles` | **пікселі** | той самий множник 120 |
| `Cell.x` / `Cell.z` | клітинки | на відміну від борда |
| `allowedWidth()` / `allowedHeight()` | **пікселі** | під час туторіалу обрізають поле до `0xf0` (240px = 2 клітинки) |

**Правило:** усе, що описує борд цілком — у пікселях; усе, що адресує конкретну
клітинку — у клітинках.

## Шари борда (їх три, не один)

1. **Ground** — підлога, з `serializedGroundTiles`. Сюди ж належить **танцпол**:
   `Board.setupDanceTileCells()` сам сканує `Ground.danceTiles()` і створює для
   них клітинки. Якщо покласти танцплитку ще й у `cells`, виходять дублікати,
   які блокують будівництво на цьому місці.
2. **Walls** — `serializedWallx` / `serializedWallz`.
3. **Cells** — меблі й обладнання, з `serializedCells` (через сеттер
   `setSerializedCells`, бо поля з такою назвою немає).

## Класифікація предметів

Предикати в `Item.java` — єдине джерело правди, і вони чутливі до `subcategory`:

```
isGroundTile() = (category 4 && subcategory 2) || category 5
isWallTile()   = category 4
isTable()      = category 1 && subcategory 1
isChair()      = category 1 && subcategory 2
isDoor()       = category 3 && subcategory 2
isDanceTile()  = category 5
```

Предмет категорії 4 з `subcategory = 0` є стіною, але **не** є підлогою — саме
тому підлога колись малювалась недійсним предметом.

Діапазони ID визначено не вгадуванням, а декодуванням спрайтів
(`tools/s8i_decode.py`): `4001–4033` — високі настінні панелі, `4500+` —
квадратні плитки підлоги.

## Як парситься відповідь сервера

`ModelObjectManager` для кожного ключа JSON:

1. пробує сеттер `set<Ключ>(...)`;
2. інакше бере публічне поле через `getField()`;
3. `NoSuchFieldException` — ковтає.

Наслідок: **зайві ключі нешкідливі, відсутні лишаються нулями/null**. Тому
мінімальний JSON не ламає гру — але й поле, яке гра розіменовує без перевірки,
мовчки стане null і впаде вже в UI.

Тип об'єкта визначається ключем `"type"`, який шукається в
`AppConfig.nameClassMap`: `UserInfo`, `Item`, `Board`, `AppConstants`,
`MarketTab`, `DjSet`, `Quest`, `CategorySlot`, `LoginInfo` тощо. Без `"type"`
словник лишиться просто `StormHashMap` і не стане моделлю.

## Напрямок даних: клієнт авторитетний

Симуляція живе на клієнті. Він накопичує дії гравця і доправляє їх **разом з
будь-яким наступним запитом** у полі `piggyBackedInfo` (URL-encoded JSON), а
всередині — `changeEvents`: рядки CSV `version,time,TAG,параметри`, склеєні `;`.

| TAG | Подія | Параметри |
|---|---|---|
| `a` | AddCell | x, z, itemId |
| `s` | SellCell | x, z, itemId |
| `ccce` | ClearCell | x, z, itemId |
| `m` | MoveCell | x, z, itemId, newX, newZ, newItemId |
| `bi` | BuyItem | itemId, quantity |
| `user` | UserInfo | setting, value |

Тобто сервер переважно **підтверджує**, а не рахує. Покупка предмета списує
гроші локально і надсилає `user,cash,<нове>`.

**Важливо:** відповідь варто завжди супроводжувати актуальним `userInfo`,
інакше HUD може перемалюватись із відповіді, де балансів немає, і показати нулі.

## Що перевіряється у відповіді

- `callSucceeded()` дивиться лише `requestErrorCode` і
  `serverErrorCode != "sessionTimeOut"`;
- `processLoginResponse()` окремо читає `success` **з кореня** відповіді
  (не з `callResult`) і вимагає ненульові `items` та `categorySlots`, інакше
  показує «Prefetch Failed»;
- підпис відповіді **не перевіряється взагалі**.

## Блокуючі виклики

Ці зупиняють UI до відповіді, тож мають відповідати завжди:
`applyChanges`, `getStoredItems`, `buyItem`, `buyCrate`, `forceUpdateData`,
`processAndroidMarketTransactions`, `processAmazonMarketTransaction`.

Делегат `buyItem` читає лише `callResult.success`, тож узагальненого успіху
достатньо.

## Рендерер падає від відсутніх даних, а не малює порожнечу

`*DriveStar` класи розіменовують записи `GameContext.driveStarData` без
перевірок. Потрібні: `factoryReady`, `contractReady`, `contractExpired`,
`statusHarvest`, `statusPrepare`, `statusIndicator`, `ready`, `watered`,
`constructableScaffolds`, `avatarTextures`, `avatarActions`, `onBoardExpansion`
(останній ще й з `southTexture`/`eastTexture`/`width`/`height`).

Так само `Item.itemView.textures` має бути масивом щонайменше на **два**
елементи — стіни індексують `textures[1]`.

`Texture.use()` звіряє `GameContext.contentCdnVersion` з
`AppConfig.CLIENT_CONTENT_CDN_VERSION`; якщо не збігаються — лізе на мертвий
CDN. Прирівнювання їх тримає рендерер на вбудованих спрайтах.

## Формат текстур `.s8i`

32-байтовий заголовок (little-endian) + 16-бітні пікселі (теж little-endian) +
альфа-маска, яку ми ігноруємо:

```
0   uint32  тег формату (1)
4   uint32  розмір розпакованих даних: w*h*3 (RGB) або w*h*4 (RGBA)
8   uint32  GL-формат: 0x1907 = RGB565, 0x1908 = RGBA4444
12  uint32  біт на піксель розпакованих даних (24 або 32)
24  float32 ширина
28  float32 висота
```

`tools/s8i_decode.py` конвертує їх у PNG, `tools/contact_sheet.py` збирає
аркуш — так обирались плитки підлоги й стін.

## Корисні перемикачі всередині гри

- `AppConfig.API_LOGGING` / `INFO_LOGGING` — вмикають докладний лог усіх
  викликів (ми їх вмикаємо патчем);
- `AppConstants.isTutorialDisabled` — глушить туторіал; без нього
  напіврозпочатий туторіал обрізає ігрове поле;
- `GameContextBase` сам пише `need to add X into GameContext` і
  `wrong value type for X` — гра буквально повідомляє, чого їй бракує.
