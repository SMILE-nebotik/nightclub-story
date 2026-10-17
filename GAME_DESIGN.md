# Nightclub Story — відновлення контенту (план)

Довідник для наповнення офлайн-бекенду реальними механіками гри, а не вигаданими
заглушками. Два джерела: пам'ять очевидця (Настікс, грав у гру) і дослідження
відкритих джерел — старі сторінки магазину, офіційний форум Storm8, вікі спільних
"Story"-ігор (Restaurant Story, Bakery Story), які діляться тим самим рушієм, що й
Nightclub Story — ми самі бачили спільні класи `com.storm8.dolphin.*` у decompiled коді.

## 1. Механіки з пам'яті очевидця (головне джерело)

- **Бар і коктейлі**: стійка, за якою готувались коктейлі. Відкривались по рівнях
  гравця. Готувались певний час — приклад: 10 "крутих" коктейлів ≈ 8 годин.
  Приготування можна прискорити за преміум-валюту ("бакси"). Чим крутіший/дорожчий
  коктейль — тим більше платили за нього при продажу.
- **Танцпол**: щоб відвідувачі танцювали, треба було купувати в магазині спеціальні
  плитки підлоги (не будь-яка підлога годилась).
- **Музика**: безкоштовна, розбита за жанрами (кантрі, рок, класика і т.д. — у нас в
  коді вже підтверджено `com.storm8.dolphin.model.DjSet`, і в скріншоті v20 видно
  реальний діалог вибору музики: R&B, Electro, Pop, Dance, Country, Hip Hop).
- **Відвідування інших клубів**: можна було зайти в клуб іншого гравця, оцінити його,
  і **вкрасти пісню**, яка там грала, собі (унікальна механіка, не з Restaurant/Bakery
  Story — варто реалізувати окремо).
- **Столики**: меблі, за якими сиділи відвідувачі.
- **Рейтинг**: 5 зірок — наскільки відвідувачам подобався клуб.
- **Розширення клубу**: клуб — одна кімната, що розширюється за гроші й рівні
  (підтверджено нижче — та сама механіка, що й в інших "Story"-іграх).

## 2. Підтверджено дослідженням

- Маркетинговий опис (Google Play / APKPure): "Create the best dance floor around —
  it can be as big as the entire club", "mix drinks on a variety of customizable
  bars", "Choose songs from in-game music or your own mp3 library", "Visit your
  friends and dance at their clubs". [APKPure](https://apkpure.com/nightclub-story%E2%84%A2/com.teamlava.nightclubstory)
- Офіційний форум Storm8 мав присвячений розділ **"Nightclub Story Discussions"**
  і два активні довідники від спільноти:
  - **"Nightclub Drinks Inventory & Chart"** — таблиця коктейлів з сортуванням,
    "mastery checklist" і калькулятором, метрики "Profit/Hr" vs "Most Profit".
    Один з коктейлів точно називався **"Dictator"**.
    [forums.storm8.com/showthread.php/18078](https://forums.storm8.com/showthread.php/18078-Nightclub-Drinks-Inventory-amp-Chart-!/page3)
  - **"Nightclub Master Box List"** — реальні назви предметів з лутбоксів:
    *Party Surprise box*: Glowstick Pillar Light, Flamingo, Rave Gem, Spark Cannon
    (звичайні), Glowstick Dancer, Glow Jar Shelf (незвичайні), Confetti Cannon,
    Clock Block (рідкісні), Countdown Tower (ексклюзив).
    *Refined Chest*: Rung Sculpture, Tree Hangar, Drink Display, Wood Fireplace
    (звичайні), Midnight Counter, Mellow Couch (незвичайні), Carnation Deco, Mellow
    Tree (рідкісні), Refined Lounge (ексклюзив).
    Сезонні скрині: Holiday Case 2012, All Hallows Chest, Holo Case, Lucky Case,
    Miami Box. [forums.storm8.com/showthread.php/27241](https://forums.storm8.com/showthread.php/27241-Nightclub-Master-Box-List)
    (сам форум зараз за WAF-захистом і недоступний напряму, дані — зі збереженого
    індексу пошуковика).
- Форум і фан-вікі `storm8central.com` **мертві** (DNS не резолвиться) — як і сам
  ігровий бекенд, інфраструктура навколо гри теж демонтована.

## 3. Спільна економіка рушія "Story" (Restaurant/Bakery Story — той самий рушій)

Ці цифри — не з Nightclub Story дослівно, а з сестринських ігор на тому самому
рушії; вони дають правильний **порядок величин і структуру формул**, яку варто
скопіювати й підлаштувати під коктейльну тематику:

- Стартова кімната **7×9**, розширюється поступово; приклад порогу: до 17×20 треба
  30 "сусідів" (друзів), до 23×26 — 60. Розширення можна або чекати (рівень +
  сусіди + монети), або миттєво купити за преміум-валюту (гемки/favor points).
  [restaurantstory.fandom.com/wiki/Expansion](https://restaurantstory.fandom.com/wiki/Expansion)
- Преміум-валюта ("gems"/"favor points") — дається за левел-апи, за N-разове
  приготування рецепту, або купується за реальні гроші.
- Додаткові слоти приготування (у нас — слоти бару) відкриваються за гемки
  (приклад: 49 гемів за слот).
- "Sonic"-версії станцій готують на 20% швидше за додаткову ціну; "Forever"-версії
  не псують приготовлене. Пряма аналогія для коктейльної станції.
  [bakerystory.fandom.com/wiki/Appliances](https://bakerystory.fandom.com/wiki/Appliances)

## 4. План наповнення (прив'язка до коду)

Усе нижче — зміни в `src/com/nightclub/offline/GameState.java` і
`Catalog.java`/`gen_catalog.py`, якщо не вказано інше.

1. **Справжні назви й категорії предметів замість "Item 4001".**
   Підставити реальні назви з Master Box List там, де категорія збігається
   (декорації, меблі), решту каталогу — за тематичними назвами по категоріях
   (ми вже маємо 306 ID, розбитих по тисячних розрядах — `categoryOf()` в
   `GameState.java`).
2. **Коктейльна станція (бар) замість миттєвого доходу.**
   Зараз `djSets()`/`DJ_SET_ID` — єдина "станція" з доходом по таймеру. Додати
   окрему модель для бару: список рецептів коктейлів з `minLevel`, часом
   приготування (хвилини) і ціною продажу — зростаючими разом. Прибрати
   прискорення за преміум-валюту поки немає реальної "купівлі" в офлайні —
   або дозволити безкоштовно, це ж офлайн-версія для одного гравця.
3. **Танцпол: окрема підкатегорія плиток.**
   У `Item.ITEM_CATEGORY_DANCE_TILE = 5` вже є в smali-константах
   (`decoded_v3/smali/.../Item.smali`). Виділити частину каталогу під танцювальні
   плитки, дати їм сенс (більше танцюючих аватарів = вищий рейтинг).
4. **Столики.** `ITEM_CATEGORY_TABLE_CHAIR = 1` — вже є в каталозі (категорія 1),
   перевірити, що аватари дійсно сідають (поведінка в smali:
   `com.storm8.app.view.*DriveStar`, подивитись чи є логіка сидіння біля столу).
5. **Рейтинг 5 зірок.** Знайти, чи рахує рушій рейтинг сам (`GameControllerBase`/
   `UserInfo`) з наявних даних (happiness, population) чи це окреме поле з
   сервера — якщо з сервера, додати обчислення в `GameState` на основі
   заповненості клубу танцюючими/сидячими аватарами.
6. **Розширення клубу.** Зараз борд фіксовано 20×20. Зробити функцію розміру
   від рівня гравця (за зразком 7×9 → 24×27 з Restaurant Story, адаптовано під
   клубну тему), і платне миттєве розширення.
7. **"Вкрасти пісню" у сусіда.** Унікальна для Nightclub Story механіка —
   нема аналога в Restaurant/Bakery Story. Знайти в smali, який API-метод
   відповідає за відвідування клубу (`getBoardForProfileId`/`visitingActivity`
   — вже видно в `StormApi.smali`) і де саме береться поточний трек — додати
   підтримку в `OfflineServer`, навіть якщо "сусід" — лише один синтетичний
   профіль для демонстрації механіки.
8. **Збереження прогресу** (Етап 4 головного плану) — незалежно від контенту,
   потрібне окремо: `OfflineServer` пише стан у `Context.getFilesDir()`,
   `login` повертає збережене, `applyChanges` мерджить і зберігає.

## Джерела

- [APKPure — опис гри](https://apkpure.com/nightclub-story%E2%84%A2/com.teamlava.nightclubstory)
- [Yahoo Sports — анонс гри, 2011](https://sports.yahoo.com/2011-03-25-nightclub-story-ios-app-store.html)
- [forums.storm8.com — Nightclub Drinks Inventory & Chart](https://forums.storm8.com/showthread.php/18078-Nightclub-Drinks-Inventory-amp-Chart-!/page3) (за WAF-захистом, дані через кеш пошуковика)
- [forums.storm8.com — Nightclub Master Box List](https://forums.storm8.com/showthread.php/27241-Nightclub-Master-Box-List) (так само)
- [restaurantstory.fandom.com/wiki/Expansion](https://restaurantstory.fandom.com/wiki/Expansion)
- [bakerystory.fandom.com/wiki/Appliances](https://bakerystory.fandom.com/wiki/Appliances)
