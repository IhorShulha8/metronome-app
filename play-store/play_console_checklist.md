# Чекліст публікації в Google Play Console (`dev.ihorshulha.metronom`)

## 1. Код на GitHub і Політика конфіденційності (1 хвилина)
1. В AI Studio натисніть іконку **GitHub** → зробіть **Commit & Push** у репозиторій `metronome-app`.
2. У GitHub відкрийте **Settings → Pages**:
   - Source: **Deploy from a branch**
   - Branch: **`main`**, Folder: **`/docs`** → **Save**.
   - У папці `docs/index.html` уже лежить готова двомовна Політика конфіденційності!
3. Ваше готове HTTPS-посилання для Play Console:  
   `https://<ваш-логін>.github.io/metronome-app/`

---

## 2. Отримання релізного `.aab`-файлу
- Згенеруйте **`.aab`** через меню налаштувань/експорту AI Studio (або відкрийте `metronome-app` в Android Studio → **Build → Generate Signed App Bundle / APK → Android App Bundle**).
- Увімкніть **Play App Signing** у Play Console (рекомендовано Google за замовчуванням).

---

## 3. Сторінка додатку (Main store listing) — усе вже згенеровано!
1. **Тексти** скопіюйте з `play-store/store_listing_uk_en.md` (українська `uk` + англійська `en-US`).
2. **Іконка додатку (`512×512 PNG`)**: `play-store/assets/icon_512x512.png`.
3. **Банер / Feature graphic (`1024×500 PNG`)**: `play-store/assets/feature_graphic_1024x500.png`.
4. **Скріншоти телефону (4 готові Pixel 8 PNG)**:
   - `play-store/screenshots/01_single_mode.png`
   - `play-store/screenshots/02_chain_mode.png`
   - `play-store/screenshots/03_presets.png`
   - `play-store/screenshots/04_dark_chain_mode.png`

---

## 4. Точні відповіді для розділу «Контент додатку» (App content)

- **Privacy Policy (Політика конфіденційності):** вставте посилання з кроку 1 (`https://<ваш-логін>.github.io/metronome-app/`).
- **Data Safety (Безпека даних):** *Does your app collect or share any of the required user data types?* → **No (Ні)**.
- **Ads (Реклама):** **No, my app does not contain ads (Ні)**.
- **App Access (Доступ):** **All functionality is available without any access restrictions**.
- **Content Rating (IARC):** категорія *Utility / Productivity / Other*, на всі питання → **No** (рейтинг **PEGI 3 / Everyone**).
- **Target Audience (Цільова аудиторія):** оберіть **13–15, 16–17, 18 and over**.
- **News / Government / Financial / Health apps:** для всіх оберіть **No**.

---

## 5. Запуск релізу
- **Новий особистий акаунт (створений після листопада 2023 р.):** створіть реліз у **Закритому тестуванні (Closed testing)**, додайте щонайменше **12 тестувальників** (Gmail) на **14 днів**, після чого відкриється доступ до **Production**.
- **Старий або корпоративний акаунт:** завантажуйте `.aab` одразу у **Робочу версію (Production)** і відправляйте на перевірку.
