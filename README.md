# Staj Başvuru Takip API'si (Internship Tracker API)

[![CI](https://github.com/Bilal1016/internship-tracker-api/actions/workflows/ci.yml/badge.svg)](https://github.com/Bilal1016/internship-tracker-api/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue)

Staj ve iş başvurularını takip etmek için yazılmış bir REST API. Şirket kaydı, kurallarla korunan bir **başvuru durum akışı**, her durum değişikliğinin **geçmişi**, **takip hatırlatmaları** ve **geri dönüş oranı istatistikleri** içeriyor.

Projeyi staja başvururken kendi ihtiyacım için yazdım. Excel tablosunda takip etmek kısa sürede karışıyordu: nereye başvurduğumu, kime ne zaman tekrar yazmam gerektiğini ve başvurularımın ne kadarına cevap geldiğini kaybediyordum.

## Özellikler

- **JWT ile kimlik doğrulama:** Kayıt olup giriş yaptıktan sonra durumsuz (stateless) Bearer token ile çalışılıyor. Şifreler BCrypt ile hash'leniyor.
- **Kullanıcı bazında veri izolasyonu:** Her sorgu giriş yapan kullanıcıyla sınırlı. Başka bir kullanıcının kaydı istendiğinde `404` dönüyor, böylece hangi id'lerin var olduğu dışarı sızmıyor.
- **Durum makinesi olarak başvuru akışı:** Sadece geçerli geçişler kabul ediliyor. Örneğin `REJECTED → INTERVIEW` reddediliyor. Her yanıt bir sonraki olası durumları `allowedNextStatuses` alanında listeliyor.
- **Denetim geçmişi:** Her durum değişikliği isteğe bağlı bir not ve zaman damgasıyla kaydediliyor.
- **Arama, filtreleme, sayfalama ve sıralama:** JPA Specification ile `status`, `companyId`, serbest metin `q` ve tarih aralığına göre.
- **Takip hatırlatmaları:** Takip tarihi geçmiş ya da önümüzdeki N gün içinde olan aktif başvurular listeleniyor.
- **İstatistikler:** Durum başına başvuru sayısı. Geri dönüş oranı ve mülakat oranı geçmiş kayıtlardan hesaplanıyor.
- **Tutarlı hata formatı:** Alan bazında doğrulama mesajlarıyla birlikte.
- **Veritabanı migration'ları:** Flyway ile. Başvurularda **optimistic locking** var.
- **OpenAPI / Swagger UI** dokümantasyonu.
- **Testler:** Birim testleri (JUnit 5, Mockito) ve uçtan uca entegrasyon testleri (MockMvc). CI testleri hem H2'de hem gerçek PostgreSQL'de çalıştırıyor.
- **Docker:** Çok aşamalı (multi-stage) imaj ve PostgreSQL içeren bir `docker-compose` kurulumu.

## Teknolojiler

| Alan | Teknoloji |
|---|---|
| Dil | Java 21 |
| Framework | Spring Boot 3.5 (Web, Data JPA, Security, Validation, Actuator) |
| Kimlik doğrulama | Spring Security + JWT (jjwt) |
| Veritabanı | PostgreSQL 16 (yerelde ve testlerde PostgreSQL modunda H2) |
| Migration | Flyway |
| Dokümantasyon | springdoc-openapi (Swagger UI) |
| Test | JUnit 5, Mockito, AssertJ, MockMvc, JaCoCo |
| DevOps | Docker, Docker Compose, GitHub Actions |

## Çalıştırma

### Seçenek 1: Yerelde çalıştırma (kurulum gerektirmez)

Varsayılan profil bellek içi H2 veritabanı kullanıyor.

```bash
./gradlew bootRun
```

Ardından **http://localhost:8080/swagger-ui.html** adresini aç.

### Seçenek 2: Docker Compose ve PostgreSQL

```bash
docker compose up --build
```

### Testleri çalıştırma

```bash
./gradlew test          # rapor: build/reports/tests/test/index.html
```

## API özeti

| Metot | Uç nokta | Açıklama |
|---|---|---|
| `POST` | `/api/auth/register` | Hesap oluşturur, JWT döner |
| `POST` | `/api/auth/login` | Giriş yapar, JWT döner |
| `GET` | `/api/auth/me` | Giriş yapmış kullanıcıyı döner |
| `GET / POST` | `/api/companies` | Şirketleri listeler / ekler |
| `GET / PUT / DELETE` | `/api/companies/{id}` | Okur / günceller / siler (başvurusu olan şirket silinemez) |
| `GET` | `/api/applications` | Arama: `status`, `companyId`, `q`, `appliedFrom`, `appliedTo`, `page`, `size`, `sort` |
| `POST` | `/api/applications` | Başvuru oluşturur (`APPLIED` ya da `WISHLIST` ile başlar) |
| `GET / PUT / DELETE` | `/api/applications/{id}` | Okur / bilgileri günceller / siler |
| `PATCH` | `/api/applications/{id}/status` | Durumu değiştirir (doğrulanır ve kaydedilir) |
| `GET` | `/api/applications/{id}/history` | Durum geçmişini döner |
| `GET` | `/api/applications/follow-ups?days=7` | Takibi yaklaşan ya da geçmiş başvuruları döner |
| `GET` | `/api/stats` | Panel istatistiklerini döner |

Hazır istekler [`requests.http`](requests.http) dosyasında.

### Örnek

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@example.com","password":"password123","fullName":"Demo"}' | jq -r .accessToken)

curl -s -X POST localhost:8080/api/companies -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"name":"Acme"}'

curl -s -X POST localhost:8080/api/applications -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"companyId":1,"jobTitle":"Backend Intern"}'
```

Hata yanıtları her zaman aynı yapıda:

```json
{
  "timestamp": "2026-12-18T10:15:30Z",
  "status": 422,
  "error": "Unprocessable Entity",
  "message": "Cannot move an application from REJECTED to INTERVIEW. Allowed: []",
  "path": "/api/applications/7/status"
}
```

## Başvuru durum akışı

| Durum | Anlamı |
|---|---|
| `WISHLIST` | Başvurmayı düşünüyorum |
| `APPLIED` | Başvurdum |
| `INTERVIEW` | Mülakat aşamasında |
| `OFFER` | Teklif geldi |
| `ACCEPTED` | Teklifi kabul ettim |
| `REJECTED` | Reddedildim |
| `WITHDRAWN` | Başvurumu geri çektim |

```mermaid
stateDiagram-v2
    [*] --> WISHLIST
    [*] --> APPLIED
    WISHLIST --> APPLIED
    WISHLIST --> WITHDRAWN
    APPLIED --> INTERVIEW
    APPLIED --> OFFER
    APPLIED --> REJECTED
    APPLIED --> WITHDRAWN
    INTERVIEW --> OFFER
    INTERVIEW --> REJECTED
    INTERVIEW --> WITHDRAWN
    OFFER --> ACCEPTED
    OFFER --> WITHDRAWN
    ACCEPTED --> [*]
    REJECTED --> [*]
    WITHDRAWN --> [*]
```

## Mimari

Kod **özelliğe göre** paketlenmiş: `auth`, `company`, `application`, `stats`. Her özelliğin kendi controller, service, repository ve DTO'ları var. Böylece birbiriyle ilgili kod bir arada duruyor.

```mermaid
flowchart LR
    İstemci -->|HTTP + JWT| Filtre[JwtAuthenticationFilter]
    Filtre --> Controller
    Controller -->|DTO| Service
    Service --> Repository
    Repository -->|JPA / Hibernate| DB[(PostgreSQL)]
    Service -.->|ApiException fırlatır| Handler[GlobalExceptionHandler]
```

```mermaid
erDiagram
    USERS ||--o{ COMPANIES : sahip
    USERS ||--o{ JOB_APPLICATIONS : sahip
    COMPANIES ||--o{ JOB_APPLICATIONS : içerir
    JOB_APPLICATIONS ||--o{ STATUS_CHANGES : kaydeder
```

```
src/main/java/com/internshiptracker
├── auth/          kayıt, giriş, mevcut kullanıcı
├── company/       şirket CRUD işlemleri
├── application/   başvurular, durum makinesi, geçmiş, arama
├── stats/         panel istatistikleri
├── security/      JWT servisi + filtre, Spring Security ayarları
├── common/        hata yönetimi, sayfalama yapısı
└── config/        OpenAPI, Clock
```

## Tasarım kararları

- **Durum yalnızca `PATCH /status` ile değişiyor:** Genel `PUT` isteği durumu değiştiremiyor. Böylece her geçiş doğrulanıyor ve geçmişe yazılıyor.
- **Oranlar mevcut durumdan değil, geçmişten hesaplanıyor:** `INTERVIEW` aşamasına gelip sonra `REJECTED` olan bir başvuru yine "mülakata çağrıldı" sayılıyor.
- **N+1 sorgu problemi yok:** Liste uç noktaları şirket bilgisini `@EntityGraph` ile aynı sorguda getiriyor.
- **`open-in-view` kapalı:** Entity'ler transaction içindeki servislerde DTO'ya dönüştürülüyor. Böylece web katmanında lazy loading yüzünden gizli sorgular çalışmıyor.
- **`Clock` enjekte ediliyor:** "Bugün başvuruldu" ya da "takibi yaklaşan" gibi tarih mantığı testlerde her zaman aynı sonucu veriyor.
- **Başka kullanıcının verisinde `403` yerine `404`:** Saldırgan hangi id'lerin var olduğunu öğrenemiyor.

## Yol haritası

- [ ] Refresh token
- [ ] Takip tarihleri için e-posta hatırlatması (zamanlanmış görev)
- [ ] CSV dışa aktarma
- [ ] React ile bir arayüz (dashboard)

## Lisans

MIT
