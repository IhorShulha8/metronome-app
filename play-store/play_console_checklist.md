# Чекліст публікації в Google Play Console (`dev.ihorshulha.metronom`)

## 1. Отримання файлу `.aab`
1. Натисніть кнопку **Publish** у чаті AI Studio (або відкрийте меню налаштувань проєкту → згенеруйте релізний `.aab` / експортуйте ZIP).
2. Переконайтеся, що в Google Play Console увімкнено **Play App Signing** (рекомендовано Google за замовчуванням).

---

## 2. Політика конфіденційності (Privacy Policy URL)
Google Play вимагає публічне HTTPS-посилання на політику конфіденційності:
1. Готовий файл уже створено: `play-store/privacy_policy.html`.
2. Найпростіший безкоштовний спосіб опублікувати його за 1 хвилину:
   - Завантажте `privacy_policy.html` (як `index.html`) у публічний репозиторій GitHub і увімкніть **GitHub Pages**, або розмістіть на своєму домені `ihorshulha.dev`.
3. Вставте отриманий HTTPS-URL у розділі **App content → Privacy policy**.

---

## 3. Точні відповіді для розділу «App content» (Контент додатку)

### Data Safety (Безпека даних)
- **Does your app collect or share any of the required user data types?** → **No** *(Ні)*
- Додаток не має дозволу `INTERNET`, не підключений до аналітики й зберігає пресети лише локально на пристрої.

### Ads (Реклама)
- **Does your app contain ads?** → **No, my app does not contain ads** *(Ні)*

### App Access (Доступ до додатку)
- **All functionality in my app is available without any access restrictions** *(Увесь функціонал доступний без входу)*

### Content Rating (Вікові обмеження IARC)
- Категорія анкети: **Reference, News, or Educational** або **Utility, Productivity, Communication, or Other**
- Усі пункти щодо насильства, азартних ігор, взаємодії користувачів, передачі даних → **No**
- Очікуваний рейтинг: **PEGI 3 / Everyone (3+)**

### Target Audience (Цільова аудиторія)
- Рекомендовано обрати: **13–15, 16–17, 18 and over** *(це позбавляє від додаткової перевірки Families Policy, зберігаючи доступ для музикантів і учнів музичних шкіл)*.

### News / Government / Financial / Health apps
- Для всіх цих розділів оберіть **No** (додаток не належить до цих категорій).

---

## 4. Графіка та сторінка додатку (Main store listing)
1. **Тексти** скопіюйте з `play-store/store_listing_uk_en.md` (українська `uk` + англійська `en-US`).
2. **Іконка додатку (512×512 PNG)**: завантажте `play-store/assets/icon_512x512.png`.
3. **Графіка для презентації / Feature graphic (1024×500 PNG)**: завантажте `play-store/assets/feature_graphic_1024x500.png`.
4. **Скріншоти телефону (мінімум 2)**: зробіть 2–4 знімки екрана зі стрімінг-емулятора або вашого телефону (вкладка «Одиночний», вкладка «Ланцюговий» із графіком темпу, панель пресетів).

---

## 5. Тестування та реліз (Production / Closed Testing)
- Якщо ваш особистий акаунт розробника створено після листопада 2023 р., Google Play вимагає спочатку провести **Закрите тестування (Closed testing)** за участю щонайменше **12 тестувальників протягом 14 днів** перед відкриттям доступу до Production.
- Для старих або організаційних акаунтів можна публікувати напряму у **Production**.
