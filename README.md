# SimpleSocial - простая социальная сеть
## Стек
- Spring Boot
- React

## Запуск API

Нужны Java 21 и переменная окружения `JWT_SECRET` со случайным секретом длиной
не менее 32 байт. В PowerShell запусти из корня репозитория:

```powershell
cd simplesocial
.\mvnw.cmd spring-boot:run
```

По умолчанию H2 хранит данные в `simplesocial/data/`.

## Подписки и лента

Для этих запросов передавай `Authorization: Bearer <accessToken>`.

| Метод и путь | Действие |
| --- | --- |
| `PUT /api/v1/users/{id}/follow` | Подписаться на пользователя |
| `DELETE /api/v1/users/{id}/unfollow` | Отписаться от пользователя |
| `GET /api/v1/users/{id}/followers` | Посмотреть подписчиков пользователя |
| `GET /api/v1/users/{id}/following` | Посмотреть его подписки |
| `GET /api/v1/posts/feed?page=0&size=20` | Получить посты авторов, на которых подписан текущий пользователь, начиная с новых |
| `GET /api/v1/posts` | Получить общую ленту |
