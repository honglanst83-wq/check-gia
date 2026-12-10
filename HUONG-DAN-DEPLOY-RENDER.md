# Đưa bản Java thành link bấm được — Hướng dẫn deploy lên Render (miễn phí)

Bản Java không tự thành link được, vì nó cần một máy chủ chạy nó 24/7.
Cách này là cách rẻ nhất, không cần thẻ tín dụng, làm một lần khoảng 15–20 phút:

- **Máy chủ:** Render (gói miễn phí) — chạy bản Java, cho ra link `https://check-gia-java.onrender.com` (tên có thể khác một chút).
- **Database thật:** Supabase Postgres (gói miễn phí) — lưu lịch sử 30 món, không mất khi server restart.

## Vì sao không dùng Postgres miễn phí của Render?

Postgres miễn phí của Render **hết hạn sau 30 ngày** rồi xóa dữ liệu, trong khi
Supabase miễn phí thì dữ liệu vẫn giữ (chỉ tạm dừng nếu 1 tuần không ai vào, mở
lại trong dashboard là chạy tiếp). Lịch sử check giá là dữ liệu làm ăn của bạn,
nên để ở Supabase cho chắc. Bạn đã có sẵn hướng dẫn tạo Supabase trong bộ code
web riêng (`check-gia-standalone`), có thể dùng chung một tài khoản Supabase đó.

## Những hạn chế của gói miễn phí — nói thật trước

- Web ngủ sau **15 phút không ai vào**, lần bấm đầu tiên phải chờ khoảng **1 phút** để nó tỉnh dậy. Bấm lần 2 trở đi thì nhanh bình thường.
- Ảnh upload lưu trong thư mục của server nên có thể mất khi deploy lại — lịch sử
  (tên, giá, tổng chi phí) thì an toàn vì nằm trong Supabase.
- Không dùng cho nhiều người cùng lúc, chỉ mình bạn dùng thì vừa đủ.
- Nếu sau này dùng nhiều, nâng lên gói trả phí của Render khoảng $7/tháng + Postgres $6/tháng là hết ngủ và hết lo mất dữ liệu.

## Chuẩn bị: 3 thứ cần có

1. Tài khoản **GitHub** (miễn phí) — để chứa code.
2. Tài khoản **Supabase** (miễn phí) — để lấy database.
3. Tài khoản **Render** (miễn phí) — để chạy web. Đăng ký bằng GitHub cho nhanh.

Mình không tự tạo tài khoản hộ bạn được, vì đó là tài khoản của chính bạn.

## Bước 1 — Đẩy code lên GitHub (repo riêng tư)

1. Vào github.com → New repository → đặt tên `check-gia-java`, chọn **Private**.
2. Trong thư mục `check-gia-java` trên máy Windows, mở Command Prompt rồi chạy:
   ```bat
   git init
   git add .
   git commit -m "check gia java"
   git branch -M main
   git remote add origin https://github.com/TEN-CUA-BAN/check-gia-java.git
   git push -u origin main
   ```
   Thay `TEN-CUA-BAN` bằng tên tài khoản GitHub của bạn.
3. Kiểm tra: file `.env` **không** được xuất hiện trên GitHub (đã chặn trong `.gitignore` rồi). File `render.yaml` và `Dockerfile` mới sửa phải có trên GitHub — Render sẽ tự build jar từ code nhờ 2 file này, bạn không cần commit file `target/*.jar`.

## Bước 2 — Lấy database trên Supabase

1. Vào supabase.com → New project → đặt tên `check-gia`, đặt mật khẩu database thật mạnh, ghi lại mật khẩu này.
2. Chờ project tạo xong (khoảng 1–2 phút) → vào **Settings → Database → Connection string**, chọn **URI**.
3. Bạn sẽ thấy một chuỗi dạng:
   `postgresql://postgres:MAT-KHAU@db.xxxxx.supabase.co:5432/postgres`
4. Đổi nó thành dạng JDBC cho Java (thêm `jdbc:` ở đầu và `?sslmode=require` ở cuối):
   `jdbc:postgresql://db.xxxxx.supabase.co:5432/postgres?sslmode=require`
   Giữ lại mật khẩu database để điền ở bước 3. Tên đăng nhập database là `postgres`.
5. Không cần tạo bảng tay — app tự tạo 2 bảng `checks` và `app_settings` trong Supabase khi chạy lần đầu (nhờ `spring.jpa.hibernate.ddl-auto=update`).

Lưu ý: nếu Supabase báo project bị tạm dừng (paused) sau 1 tuần không dùng, vào dashboard bấm **Resume** là xong, dữ liệu vẫn còn nguyên.

## Bước 3 — Tạo web service trên Render

1. Vào render.com → **New → Web Service** → chọn repo `check-gia-java` vừa đẩy lên.
2. Render hỏi về `render.yaml`: bấm **Apply** (hoặc tạo service rồi kiểm tra lại các mục dưới đây khớp là được).
3. Cài đặt service:
   - **Runtime:** Docker
   - **Plan:** Free
   - **Dockerfile Path:** `./Dockerfile`
4. Vào mục **Environment**, điền các biến sau:
   | Biến | Giá trị |
   |---|---|
   | `APP_USERNAME` | `olivia` |
   | `APP_PASSWORD` | mật khẩu đăng nhập web do bạn tự đặt (nhớ kỹ, đây là mật khẩu để vào web) |
   | `SPRING_DATASOURCE_URL` | chuỗi JDBC ở Bước 2, ví dụ `jdbc:postgresql://db.xxxxx.supabase.co:5432/postgres?sslmode=require` |
   | `SPRING_DATASOURCE_DRIVER` | `org.postgresql.Driver` |
   | `SPRING_DATASOURCE_USERNAME` | `postgres` |
   | `SPRING_DATASOURCE_PASSWORD` | mật khẩu database Supabase ở Bước 2 |
   | `OPENAI_API_KEY` | để trống cũng được — không có key thì server dùng tesseract đã cài sẵn trong Dockerfile để đọc giá từ ảnh |
5. Bấm **Create Web Service**. Lần deploy đầu mất khoảng **5–10 phút** (Render tải Maven, build jar, cài tesseract).
6. Khi trạng thái hiện **Live**, bấm vào link `https://check-gia-java.onrender.com` → đăng nhập bằng `olivia` + mật khẩu ở bước 4 là dùng được.

## Kiểm tra nhanh sau khi deploy

1. Mở link, đăng nhập được, trang check giá hiện ra.
2. Nhập thử 1 món: Dell Latitude 7320, giá nhập 47.980 yên, ship 180.000đ/kg × 1,5 kg, phí bưu chính 1.540 yên tính cả lô → tổng chi phí phải ra khoảng 8.094.780đ/máy với 2 máy (đã kiểm chứng trên bản local).
3. Bấm **Lưu món này**, tải lại trang, món đó vẫn còn — nghĩa là Supabase đã lưu đúng.
4. Chụp thử 1 tấm ảnh có tem giá rõ: nếu ảnh đọc được thì giá tự điền, không thì nhập tay như bình thường.

## Nếu deploy lỗi

- **Build fail vì thiếu jar:** kiểm tra trên GitHub đã có `Dockerfile` bản mới (dòng đầu là `FROM maven:3.9...`) chưa. Dockerfile cũ copy file `target/*.jar` nên Render build sẽ lỗi vì `target/` không có trên GitHub.
- **Lỗi kết nối database:** kiểm tra lại chuỗi JDBC — hay sai nhất là thiếu `?sslmode=require`, sai mật khẩu database, hoặc dùng nhầm mật khẩu đăng nhập web.
- **Mở link báo lỗi sau 1 phút:** xem log trên Render (mục **Logs**). Lỗi hay gặp là sai biến môi trường ở bước 4.
- **Web ngủ, bấm mãi không lên:** chờ 1 phút rồi tải lại trang. Đây là giới hạn của gói miễn phí, không phải lỗi.

## Còn bản link tĩnh thì sao?

Bản link tĩnh vẫn dùng được bình thường, mở ngay không cần deploy:

**https://muse.ai/s/check-gia-do-cu-link-xlf6xj08xpcbx0xx/G7cjAKrTQLpercrQroT69K5nvca-ofA2TkGTiMBq5jY**

Bản đó lưu lịch sử trong trình duyệt của máy bạn (tối đa 30 món), không có đăng nhập
riêng và không có database thật. Bản Java sau khi deploy thì có đăng nhập riêng và
lưu lịch sử trong database, dùng được trên mọi máy chỉ cần có link + mật khẩu.

## Đã sửa trong bộ code để deploy được

- `Dockerfile`: đổi thành build 2 giai đoạn — Render tự chạy Maven build jar từ code, không cần commit file jar; đồng thời cài sẵn `tesseract-ocr` (tiếng Nhật + Anh + Việt) để OCR đọc giá từ ảnh ngay trên server, không cần key OpenAI.
- `render.yaml` (mới): khai báo sẵn service Render dùng Docker, gói miễn phí, các biến môi trường cần điền.
- `.dockerignore` (mới): không gửi `target/`, `data/`, `.env` lên Render, build nhanh và không lộ mật khẩu.

Chưa kiểm chứng được: mình chưa deploy thật bằng tài khoản Render / Supabase của bạn,
chưa test build Docker trên máy thật (máy làm việc hiện tại không có Docker/Java),
nên lần deploy đầu bạn làm theo đúng các bước trên, lỗi ở bước nào thì chụp màn hình
lỗi gửi mình, mình sửa tiếp cho.
