# PX-to-CM Calibration cho Android

## Vấn đề

Android **không có đơn vị cm hoặc inch** trong hệ thống. Nó chỉ biết:
- **Pixel** — điểm ảnh vật lý trên màn hình
- **dpi** (dots per inch) — mật độ điểm ảnh do **driver/Nhà SX báo cáo**

Con số dpi này **có thể sai lệch so với thực tế**, dẫn đến đo đạc không chính xác.

---

## Công thức nền tảng

```
px_per_mm  = DisplayMetrics.ydpi / 25.4
px_per_cm  = px_per_mm * 10
px_per_inch = px_per_mm * 25.4 = DisplayMetrics.ydpi
```

| Đại lượng | Công thức | Ví dụ (ydpi=320) |
|---|---|---|
| px/mm | `ydpi / 25.4` | ~12.6 px/mm |
| px/cm | `ydpi / 25.4 * 10` | ~126 px/cm |
| px/inch | `ydpi` | 320 px/inch |

### Cách đọc DisplayMetrics trong Android

```kotlin
val metrics = resources.displayMetrics
val xdpi = metrics.xdpi    // mật độ theo chiều ngang
val ydpi = metrics.ydpi    // mật độ theo chiều dọc
val densityDpi = metrics.densityDpi  // bucket (mdpi/hdpi/xhdpi...)
```

> **Lưu ý:** `densityDpi` là giá trị **làm tròn theo bucket** (160/240/320/480...), không dùng để tính toán vật lý. Chỉ dùng `xdpi` và `ydpi`.

---

## Cách hiệu chỉnh (Calibration)

Vì dpi từ driver có thể sai, cần cơ chế hiệu chỉnh để người dùng tự canh chỉnh.

### Cách 1: Hiệu chỉnh qua vật có kích thước biết trước (VONGTRON_PHI)

Người dùng đặt vật có đường kính đã biết lên màn hình, kéo vòng tròn khớp với vật, nhập kích thước thật → tính ngược `pixelsPerMm`.

```kotlin
// Trong MeasurementViewModel.kt
fun updatePixelsPerMm(knownDimensionMm: Double) {
    // circleRadius là bán kính vòng tròn trên màn hình (px)
    val newPixelsPerMm = circleRadius * 2.0 / knownDimensionMm
    viewModelScope.launch {
        dataStore.savePixelsPerMm(newPixelsPerMm)
    }
}
```

**Công thức:**
```
pixelsPerMm = (circleRadius_px * 2) / knownDiameter_mm
```

Lưu vào DataStore (`pixels_per_mm`), mặc định fallback = 10.0.

### Cách 2: Hiệu chỉnh bằng 2 thanh trượt tinh/thô (Level app)

Dùng `ydpi` từ hệ thống làm gốc, sau đó nhân với hệ số điều chỉnh:

```java
// Level.java
public float getDpmmCal(int progress, int coarseProgress){
    float dpmm = getResources().getDisplayMetrics().ydpi / 25.4;
    return dpmm * (1 + (progress + coarseProgress - 100f - 2000f) / 5000f);
}
```

| Tham số | Range | Default | Ý nghĩa |
|---|---|---|---|
| `progress` (fine) | 0–200 | 100 | Tinh chỉnh, step = 0.02% |
| `coarseProgress` (coarse) | 0–6000 | 2000 | Thô, step = 0.02% |

Hệ số điều chỉnh: `factor = (progress + coarseProgress - 2100) / 5000`

Giá trị factor từ **-0.42** đến **+0.42** (tức ±42%).

### Cách 3: Dùng scale thực tế từ ảnh chụp

Chụp ảnh vật có kích thước biết trước cùng thước kẻ → dùng xử lý ảnh để đếm pixel giữa 2 vạch → tính chính xác px_per_mm.

---

## Công thức chuyển đổi đơn vị (dùng trong VONGTRON_PHI)

```kotlin
// Enum đơn vị (MeasurementDataStore.kt)
enum class MeasurementUnit(val label: String, val factorToMm: Double) {
    MM("mm", 1.0),
    CM("cm", 10.0),
    INCH("inch", 25.4)
}
```

```kotlin
// Các hàm tính toán (MeasurementViewModel.kt)
fun getDisplayRadius(pxPerMm: Double, unit: MeasurementUnit): Double {
    val mm = circleRadius / pxPerMm
    return mm / (unit.factorToMm / MeasurementUnit.MM.factorToMm)
}

fun getDisplayDiameter(pxPerMm: Double, unit: MeasurementUnit): Double {
    val mm = (circleRadius * 2.0) / pxPerMm
    return mm / (unit.factorToMm / MeasurementUnit.MM.factorToMm)
}

fun getDisplayCircumference(pxPerMm: Double, unit: MeasurementUnit): Double {
    val mm = (2 * PI * circleRadius) / pxPerMm
    return mm / (unit.factorToMm / MeasurementUnit.MM.factorToMm)
}

fun getDisplayArea(pxPerMm: Double, unit: MeasurementUnit): Double {
    val radiusMm = circleRadius / pxPerMm
    val areaMm2 = PI * radiusMm.pow(2.0)
    val unitFactor = unit.factorToMm / MeasurementUnit.MM.factorToMm
    return areaMm2 / unitFactor.pow(2.0)
}
```

---

## Sai số dự kiến

| Phương pháp | Sai số ước tính |
|---|---|
| Chỉ dùng `ydpi` từ driver | 2–10% |
| Hiệu chỉnh thủ công (mắt thường) | 1–2% |
| Hiệu chỉnh bằng ảnh chụp + xử lý | <0.5% |
| Thiết bị đo chuyên dụng | <0.1% |

Nguyên nhân sai số:
- Driver báo sai dpi
- Mắt thường không canh chính xác ±0.5mm
- Thanh trượt hiệu chỉnh có bước nhảy hữu hạn
- Màn hình không phẳng tuyệt đối
- Nhiệt độ ảnh hưởng giãn nở (không đáng kể)

---

## Các điểm cần lưu ý trong VONGTRON_PHI

1. **Fallback value**: `DEFAULT_PIXELS_PER_MM = 10.0` → tương đương 254 dpi. Nên cải thiện bằng cách đọc `DisplayMetrics.ydpi` lần đầu.
2. **Có thể kết hợp Cách 1 + Cách 2**: Cho người dùng nhập đường kính biết trước để tính baseline, rồi thêm thanh trượt fine-tune ±10%.
3. **Lưu ý `xdpi` vs `ydpi`**: Đo theo chiều dọc màn hình nên dùng `ydpi`, đo theo chiều ngang dùng `xdpi`.

---

## Tham khảo

- [Level app (avianey/Level)](https://github.com/avianey/Level) — bubble level + ruler với 2 thanh trượt calibration
- [Privacy Friendly Ruler (SecUSo)](https://github.com/SecUSo/privacy-friendly-ruler) — thước đo dùng Canvas
- `MeasurementDataStore.kt`, `MeasurementViewModel.kt`, `MainScreen.kt` trong project hiện tại
