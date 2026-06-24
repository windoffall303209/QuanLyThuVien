# AudioFeatureDemo

Demo Android offline cho bài toán nhận diện đặc trưng âm thanh ngắn 1–3 giây.

## Chức năng

- Đặt tên bản ghi, ví dụ: `message1`, `message2`, `facebook1`, `facebook2`, `tinnhan1`.
- Bấm **Ghi & thêm mẫu 3s** để ghi âm, trích đặc trưng và lưu vào DB local.
- Bấm **Query: ghi 3s & tìm kiếm** để ghi âm query và tìm top kết quả bằng DTW.
- Bấm **Đánh giá Precision/Recall/F1/MAP@5** để chạy leave-one-out evaluation trên toàn bộ mẫu đã lưu.
- Bấm **Xóa tất cả** để reset DB local.

## Pipeline DSP

```text
AudioRecord 16kHz mono PCM16
→ Float [-1, 1]
→ Energy VAD / trim silence
→ Validate duration + peak volume
→ Peak normalize
→ Pre-emphasis alpha=0.97
→ Frame 25ms, hop 10ms
→ Hamming window
→ FFT 512
→ Mel filterbank 40
→ MFCC 20
→ CMVN
→ Delta + Delta-Delta
→ Feature matrix [frames][60]
→ Exact DTW normalized với Sakoe-Chiba band 15%
```

## Cách đánh giá

Tên mẫu được gom nhóm bằng cách bỏ số ở cuối:

```text
message1  -> group message
message2  -> group message
facebook1 -> group facebook
facebook2 -> group facebook
```

Khi bấm đánh giá, app dùng từng mẫu làm query và so với các mẫu còn lại. Mẫu cùng group là relevant. Những group chỉ có 1 mẫu sẽ bị skip vì không có positive pair.

Metric hiển thị:

- Precision@5
- Recall@5
- F1@5
- MAP@5
- Top1 accuracy

## Cấu hình Android

- Java source code, không dùng third-party dependency.
- Local DB dùng `SQLiteOpenHelper`.
- UI viết programmatic trong `MainActivity` để demo gọn.
- Min SDK 26.
- Compile SDK 35.
- Android Gradle Plugin 8.4.0.

## Lưu ý thực tế

- Nên ghi ít nhất 2–5 mẫu cho mỗi group/nội dung để đánh giá có ý nghĩa.
- Score DTW càng nhỏ càng giống.
- Threshold nhận diện không hardcode sẵn vì phụ thuộc mic, môi trường và giọng. Hãy nhìn phân bố score positive/negative trong phần đánh giá rồi chọn threshold.
- Bản demo này dùng exact DTW trực tiếp toàn DB vì quy mô 10–200 mẫu rất nhỏ. Nếu DB lớn hơn nhiều, có thể thêm tầng global pooling + cosine để lọc top K trước DTW.

## Self-test đã chạy trong container

Xem `self_test_output.txt`. Test này tạo tín hiệu tổng hợp, kiểm tra:

- MFCC/Delta/Delta-Delta extract ra đúng shape.
- DTW cùng nhóm nhỏ hơn DTW khác nhóm.
- Serialize/deserialize feature BLOB không làm sai dữ liệu.
