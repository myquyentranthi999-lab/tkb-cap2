package vn.edu.vhu.studenttimetable.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;
import android.util.Base64;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * Tiện ích xử lý ảnh đại diện: đọc ảnh từ thư viện, tự động cắt vuông + nén gọn (256x256 JPEG Base64)
 * và hiển thị bo tròn mượt mà trên Trang chủ, Hồ sơ & Chỉnh sửa hồ sơ.
 */
public class AvatarViewHelper {

    public static String encodeUriToBase64(Context context, Uri uri) {
        if (context == null || uri == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(is, null, bounds);
            }

            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            int sampleSize = 1;
            while (maxDim / (sampleSize * 2) >= 512) {
                sampleSize *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize;
            Bitmap decoded;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                decoded = BitmapFactory.decodeStream(is, null, opts);
            }
            if (decoded == null) return null;

            int side = Math.min(decoded.getWidth(), decoded.getHeight());
            int x = (decoded.getWidth() - side) / 2;
            int y = (decoded.getHeight() - side) / 2;
            Bitmap square = Bitmap.createBitmap(decoded, x, y, side, side);
            Bitmap scaled = Bitmap.createScaledBitmap(square, 256, 256, true);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos);
            byte[] bytes = baos.toByteArray();

            if (scaled != square) scaled.recycle();
            if (square != decoded) square.recycle();
            decoded.recycle();

            return Base64.encodeToString(bytes, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    public static void bindAvatar(ImageView imageView, TextView initialsView, String avatarBase64, String initials) {
        if (initialsView != null && initials != null) {
            initialsView.setText(initials);
        }
        if (imageView == null) return;

        if (avatarBase64 != null && !avatarBase64.trim().isEmpty()) {
            Bitmap circle = decodeCircularBitmap(avatarBase64);
            if (circle != null) {
                imageView.setImageBitmap(circle);
                imageView.setVisibility(View.VISIBLE);
                if (initialsView != null) initialsView.setVisibility(View.INVISIBLE);
                return;
            }
        }
        imageView.setImageDrawable(null);
        imageView.setVisibility(View.GONE);
        if (initialsView != null) initialsView.setVisibility(View.VISIBLE);
    }

    private static Bitmap decodeCircularBitmap(String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            Bitmap raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (raw == null) return null;

            int size = Math.min(raw.getWidth(), raw.getHeight());
            Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new BitmapShader(raw, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            float r = size / 2f;
            canvas.drawCircle(r, r, r, paint);
            raw.recycle();
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}
