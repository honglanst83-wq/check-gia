# Check Giá Đồ Điện Tử Cũ — Bản Java thật thụ

Web app Java chạy thật được trên Windows và Chrome: có **backend Spring Boot**,
**database thật** (H2 file mặc định, tùy chọn Postgres), **đăng nhập riêng** chỉ
Olivia dùng được, lưu lịch sử vào database, upload ảnh và OCR đọc giá trong ảnh.

Đây là bản Java của app “Check Giá Đồ Điện Tử Cũ” — kế thừa toàn bộ logic đã sửa
ở bản link tĩnh (USD thập phân, tỷ giá 1.000, phí bưu chính cả lô/từng máy,
cảnh báo thiếu 3 số 0, OCR cắt từ khóa phí gửi, dark mode, lưu nháp, lịch sử,
phí dịch vụ/thuế, phí khác tại Việt Nam, nút cập nhật tỷ giá).

## Tính năng

- **Giao diện tiếng Việt**, responsive cho Windows và iOS, chụp ảnh bằng điện thoại
  (`capture="environment"`) và tải ảnh lên.
- **Nhập:** tên sản phẩm, giá nhập VNĐ/JPY/USD/CNY/KRW (USD/CNY giữ 2 số lẻ —
  49.99 không thành 4.999), tỷ giá (gõ `1.000` hiểu là 1000, số kg `1,5` được),
  phí vận chuyển/kg, phí bưu chính có tiền tệ riêng + lưu giá gốc để đổi tỷ giá
  tự tính lại, chọn tính phí bưu chính **cho cả lô** hay **từng máy**, số kg,
  số lượng, phí dịch vụ/thuế % tính trên giá nhập, phí khác/sửa chữa/đóng gói VNĐ.
  Cảnh báo vàng nếu nhập VNĐ 1–999 (nghi thiếu 3 số 0).
- **Công thức giá vốn:**
  `tổng = số lượng × (giá nhập × tỷ giá × (1 + thuế/dịch vụ %) + phí ship/kg × kg)`
  `+ phí bưu chính (cả lô: cộng 1 lần; từng máy: × số lượng) + phí khác`
  → tổng chi phí, giá vốn/máy, lãi ròng, nhận định tốt/lãi mỏng/rủi ro, giá bán gợi ý.
- **Tỷ giá:** nút “Cập nhật tỷ giá mới nhất” gọi API miễn phí `open.er-api.com`,
  mất mạng thì dùng tỷ giá đã lưu gần nhất. Tỷ giá chỉnh tay được nhớ theo từng
  tiền tệ; nút “Làm món mới” không xóa tỷ giá đó.
- **Ảnh OCR:** upload ảnh, server thử đọc giá nhập và phí bưu chính. Chỉ điền
  khi ảnh ghi rõ giá (tem giá / tin rao / hóa đơn). Logic đã sửa: cắt số từ từ
  khóa `送料|配送料|shipping|phí gửi` trở về cuối dòng mới trích số (không lấy
  nhầm giá sản phẩm thành phí ship); chỉ loại số 2020–2035 khi kèm ký tự ngày
  tháng (年, /, -); tiền xử lý ảnh dark mode (grayscale, tăng tương phản, đảo
  màu nếu ảnh tối).
- **Check giá:** mở link tìm kiếm đúng từ khóa trên Chợ Tốt, Facebook Marketplace,
  Shopee, Google, kèm nút “Tìm từ khóa rút gọn” chỉ lấy 2–3 từ đầu
  (VD: Dell Latitude 7320). Nhập giá thị trường tham khảo tay để so sánh, hiện
  khoảng thấp–trung vị–cao nếu có nhiều giá.
- **Lưu lịch sử:** tối đa 30 món trong database, xem lại, xóa, xuất CSV mở được
  bằng Excel. Các ô nhập được lưu nháp vào localStorage — chuyển sang app
  Camera hay Chợ Tốt/Facebook rồi quay lại không mất dữ liệu.

## Chạy trên Windows

### Cần có
- **JDK 17 trở lên** — tải tại https://adoptium.net (chọn Temurin 17, Windows x64).
  Kiểm tra: mở Command Prompt gõ `java -version`.
- **Maven 3.9+** — tải tại https://maven.apache.org/download.cgi, giải nén và
  thêm thư mục `bin` vào PATH. Kiểm tra: `mvn -version`.
  (Hoặc dùng Maven Wrapper nếu đã có sẵn `mvnw` — bản này chưa kèm wrapper.)

### Chạy nhanh
```bat
copy .env.example .env
REM Mo .env bang Notepad, doi APP_PASSWORD thanh mat khau manh cua ban
run-windows.bat
```
Mở Chrome: **http://localhost:8080** → đăng nhập bằng tài khoản trong `.env`.

### Chạy bằng file jar (để chạy như “web thật” trên máy)
```bat
mvn clean package -DskipTests
java -jar target\check-gia-java-1.0.0.jar
```
File jar chạy độc lập, không cần Maven sau khi build xong. Dữ liệu lưu trong
thư mục `data/` cạnh file jar (database H2 + ảnh upload).

### Chạy trên Linux / macOS
```bash
cp .env.example .env   # sua APP_PASSWORD
./run.sh               # hoac: ./run.sh jar
```

## Đổi mật khẩu

Đặt biến môi trường trước khi chạy (Windows):
```bat
set APP_USERNAME=olivia
set APP_PASSWORD=mat-khau-manh-cua-ban
```
Hoặc ghi vào file `.env`. **Không commit file `.env` lên git** (đã có trong
`.gitignore`). Nếu không đặt `APP_PASSWORD`, app tự sinh mật khẩu ngẫu nhiên và
in ra màn hình lúc khởi động — hãy đổi ngay.

## Biến môi trường

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `APP_USERNAME` | `olivia` | Tên đăng nhập duy nhất |
| `APP_PASSWORD` | *(tự sinh)* | Mật khẩu đăng nhập |
| `PORT` | `8080` | Cổng web |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:file:./data/checkgia` | URL database |
| `SPRING_DATASOURCE_DRIVER` | `org.h2.Driver` | Driver DB |
| `SPRING_DATASOURCE_USERNAME` / `..._PASSWORD` | `sa` / rỗng | Tài khoản DB |
| `APP_UPLOAD_DIR` | `./data/photos` | Thư mục lưu ảnh |
| `OPENAI_API_KEY` | *(trống)* | Key OpenAI vision để đọc giá trong ảnh (tùy chọn) |
| `OPENAI_MODEL` | `gpt-4o-mini` | Model vision |
| `RATES_API_URL` | `https://open.er-api.com/v6/latest/USD` | API tỷ giá miễn phí |

## Deploy lên server riêng

### Cách 1 — VPS (Ubuntu) + Docker
```bash
mvn clean package -DskipTests
docker build -t check-gia .
docker run -d -p 8080:8080 \
  -e APP_USERNAME=olivia -e APP_PASSWORD='mat-khau-manh' \
  -e OPENAI_API_KEY='sk-...' \
  -v /srv/checkgia/data:/app/data \
  --restart unless-stopped --name check-gia check-gia
```
Sau đó dùng Nginx/Caddy làm reverse proxy + HTTPS cho tên miền của bạn.

### Cách 2 — Render (miễn phí) + Supabase Postgres — cách khuyên dùng để có link
Xem hướng dẫn từng bước đầy đủ trong **`HUONG-DAN-DEPLOY-RENDER.md`**.
Tóm tắt: đẩy code lên repo GitHub riêng tư → tạo project Supabase miễn phí, lấy
chuỗi JDBC → tạo Web Service trên Render từ `render.yaml` (Docker, gói miễn phí,
Render tự build jar nhờ Dockerfile multi-stage, không cần commit `target/*.jar`).
Đặt biến môi trường `APP_PASSWORD`, `SPRING_DATASOURCE_URL` (dạng
`jdbc:postgresql://...?sslmode=require`), `SPRING_DATASOURCE_DRIVER=org.postgresql.Driver`,
`SPRING_DATASOURCE_USERNAME=postgres`, `SPRING_DATASOURCE_PASSWORD` (mật khẩu Supabase).

Lưu ý: **đừng dùng Postgres miễn phí của Render** — nó hết hạn sau 30 ngày rồi xóa
dữ liệu. Dùng Supabase Postgres miễn phí thì dữ liệu lịch sử vẫn giữ. Gói miễn phí
của Render ngủ sau 15 phút không ai vào, lần bấm đầu chờ khoảng 1 phút để tỉnh dậy.

### Cách 3 — VPS chạy trực tiếp bằng jar + systemd
Copy file jar lên server, tạo file `/etc/systemd/system/check-gia.service`
(trỏ `ExecStart=/usr/bin/java -jar /opt/check-gia/check-gia-java-1.0.0.jar`,
`EnvironmentFile=/opt/check-gia/.env`), rồi `systemctl enable --now check-gia`.

## API / endpoint

| Endpoint | Mô tả |
|---|---|
| `GET /` | Trang check giá |
| `GET /lich-su` | Lịch sử (tối đa 30 món) |
| `POST /luu` | Lưu 1 lần check (kèm ảnh) |
| `POST /xoa?id=` | Xóa 1 món |
| `GET /xuat-csv` | Xuất CSV (Excel) |
| `GET /api/ty-gia` | Tỷ giá hiện tại |
| `POST /api/ty-gia/cap-nhat` | Cập nhật tỷ giá mới nhất |
| `POST /api/tinh` | Tính toán (JSON) |
| `POST /api/ocr` | Upload ảnh → đọc giá nhập / phí bưu chính |

## Cấu trúc dự án

```
check-gia-java/
├── pom.xml                          Spring Boot 3, Java 17, Maven
├── README.md                        File nay
├── .env.example                     Mau bien moi truong (khong co key that)
├── run-windows.bat / run.sh         Chay nhanh
├── Dockerfile                       Deploy Docker
└── src/
    ├── main/java/com/checkgia/
    │   ├── CheckGiaApplication.java
    │   ├── config/  SecurityConfig.java (1 tai khoan, BCrypt)
    │   │            WebConfig.java (phuc vu anh /photos/**)
    │   ├── model/   Check.java, AppSetting.java (JPA entity)
    │   ├── repository/ CheckRepository.java, AppSettingRepository.java
    │   ├── service/ PriceCalculator.java (toan bo cong thuc + parse)
    │   │            OcrPriceExtractor.java (trich gia tu text OCR)
    │   │            ImagePreprocessor.java (grayscale/contrast/invert dark mode)
    │   │            OcrService.java (OpenAI vision hoac tesseract CLI)
    │   │            ExchangeRateService.java (open.er-api.com + fallback)
    │   │            CheckService.java (lich su 30 mon + xuat CSV)
    │   └── web/     CheckController.java (trang + API)
    ├── main/resources/
    │   ├── application.properties   H2 mac dinh, Postgres qua bien moi truong
    │   ├── templates/ index.html, login.html, history.html (Thymeleaf)
    │   └── static/css/style.css, static/js/app.js
    └── test/java/com/checkgia/
        ├── PriceCalculatorTest.java  USD 49.99, ty gia 1.000, phi buu chinh ca lo...
        └── OcrPriceExtractorTest.java  cat tu khoa phi gui, nam 2024...
```

## Đã kiểm chứng (10/12/2026, trong máy ảo build)

- `mvn test` — **16/16 test pass, BUILD SUCCESS** (11 test PriceCalculator:
  USD 49.99, tỷ giá `1.000` → 1000, tỷ giá `25935.8` → 25935.8, phí bưu
  chính cả lô, cảnh báo thiếu 3 số 0; 5 test OcrPriceExtractor: cắt số từ
  từ khóa phí gửi, loại năm chỉ khi kèm ký tự ngày tháng).
- `mvn clean package -DskipTests` — build thành công, sinh
  `target/check-gia-java-1.0.0.jar` (~53 MB), chạy được bằng `java -jar`.
- Khởi động thử bằng `java -jar` (cổng 18080, tài khoản test):
  `/login` trả **200**, `/` chưa đăng nhập chuyển **302** về `/login`,
  đăng nhập xong vào trang chính **200**; `/api/ty-gia` trả đúng tỷ giá
  mặc định (JPY 161, USD 25935.8, CNY 3660, KRW 17.6).
- `POST /api/tinh` — ví dụ Dell Latitude 7320 (47.980 JPY × 161, ship
  180.000đ/kg × 1,5 kg, 2 máy, phí bưu chính 200.000đ tính cả lô, giá thị
  trường 9.375.000 / 9.900.000đ) cho đúng **tổng 16.189.560đ, vốn/máy
  8.094.780đ**, trung vị 9.637.500đ, nhận định “Giá nhập tốt”, giá bán gợi
  ý 9.650.000đ, từ khóa rút gọn “Dell Latitude 7320”. Ví dụ USD 49.99 ×
  25.935,8 = **1.296.530,64đ** (đúng, không thành 499,9 USD).
- Lưu món qua `POST /luu` (302 về `/lich-su`), trang lịch sử hiện đúng món
  vừa lưu, `/xuat-csv` xuất đúng 1 dòng CSV có BOM (mở được bằng Excel).
- `POST /api/ocr` khi chưa có key: trả trạng thái `NOT_CONFIGURED` kèm
  thông báo rõ “chưa có OPENAI_API_KEY và chưa cài tesseract — nhập giá
  tay, web không đoán giá từ ảnh”; gửi POST không kèm ảnh trả
  `{"ok":false,"message":"Chua chon anh."}` (không lỗi 500).
- `POST /api/ty-gia/cap-nhat` khi không tới được API: trả `ok:false` kèm
  thông báo và **giữ nguyên tỷ giá đã lưu** (fallback hoạt động).
- Quét code: không có API key / mật khẩu thật nào được hardcode.

Lưu ý khi build/kiểm chứng: đã sửa 3 lỗi phát hiện lúc chạy thử —
(1) H2 không cho `AUTO_SERVER=TRUE` kèm `DB_CLOSE_ON_EXIT=FALSE` trong
URL; (2) tên cột `key` và `value` của bảng `app_settings` là từ khóa
dự trữ của H2 nên đã đổi thành `setting_key` / `setting_value`;
(3) form login/lưu/xóa thiếu token CSRF nên đăng nhập bị trả về trang
login; (4) `parseRate` coi dấu chấm luôn là hàng nghìn nên tỷ giá USD
`25935.8` bị đọc thành 259358 — đã đổi sang quy tắc dấu phân cách cuối
cùng (phần sau có đúng 3 chữ số thì là hàng nghìn, 1–2 chữ số thì là
thập phân), áp dụng cả phía Java và JavaScript.

## Chưa kiểm chứng / giới hạn còn lại

- **Chưa deploy thật** lên VPS/Render/Railway bằng tài khoản của Olivia
  (không tự tạo tài khoản hộ), chưa test camera thật trên iPhone, chưa test OCR
  bằng key OpenAI thật hay bằng `tesseract` thật. Nút “Cập nhật tỷ giá” chỉ
  mới kiểm chứng được nhánh **fallback** (khi mất mạng thì giữ tỷ giá đã lưu),
  chưa kiểm chứng được lần gọi thành công tới `open.er-api.com` trong môi
  trường build này.
- **Facebook / Chợ Tốt không có API mở** nên bản Java cũng không tự lấy giá
  từ Facebook được — vẫn dùng link tìm kiếm + nhập giá tham khảo tay, giống
  bản link tĩnh. Đây là giới hạn của nền tảng, không phải của code.
- OCR phụ thuộc chất lượng ảnh và key (nếu dùng OpenAI vision thì tốn phí nhỏ
  theo mức dùng của OpenAI; nếu dùng `tesseract` thì phải cài tesseract trên
  server). Đọc sai thì sửa tay được.
- Lịch sử trong app Muse cũ **không tự mang sang** bản Java này.
- H2 file phù hợp dùng 1 người trên 1 máy/VPS. Nếu nhiều người dùng cùng lúc
  hoặc cần sao lưu chuyên nghiệp, hãy chuyển sang Postgres (xem bảng biến môi
  trường và mục Deploy).
