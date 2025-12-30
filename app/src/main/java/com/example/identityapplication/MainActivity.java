package com.example.identityapplication;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;

public class MainActivity extends AppCompatActivity {

    private Button button;
    private ImageView imageView;
    private TextView textView;

    public static final int TAKE_PHOTO = 1;
    private Uri imageUri;

    private static final int CAMERA_PERMISSION = 100;

    /** 接收腾讯云返回 */
    private Handler handler = new Handler(Looper.getMainLooper(), msg -> {
        if (msg.what == 200) {
            parseResult((String) msg.obj);
        } else {
            textView.setText("身份认证失败");
        }
        return true;
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        button = findViewById(R.id.button);
        imageView = findViewById(R.id.imageView);
        textView = findViewById(R.id.tv_result);

        button.setOnClickListener(v -> checkPermission());
    }

    // ================= 权限 =================

    private void checkPermission() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA
        ) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION
            );
        } else {
            openCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            Toast.makeText(this, "未授予相机权限", Toast.LENGTH_SHORT).show();
        }
    }

    // ================= 打开相机 =================

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.TITLE, "id_card");
        values.put(MediaStore.Images.Media.DESCRIPTION, "ID Card Photo");

        imageUri = getContentResolver()
                .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

        intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);

        startActivityForResult(intent, TAKE_PHOTO);
    }


    // ================= 拍照回调 =================

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == TAKE_PHOTO && resultCode == RESULT_OK) {
            try {
                //  直接从 URI 读取原图
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(
                        getContentResolver(), imageUri
                );

                if (bitmap == null) {
                    textView.setText("原图获取失败");
                    return;
                }

                // 可选：限制最大尺寸，防止 OOM
                bitmap = Bitmap.createScaledBitmap(
                        bitmap,
                        bitmap.getWidth() / 2,
                        bitmap.getHeight() / 2,
                        true
                );

                imageView.setImageBitmap(bitmap);
                textView.setText("正在进行身份认证...");

                upload(bitmap);

            } catch (Exception e) {
                textView.setText("读取原图失败");
                Log.e("Camera", Log.getStackTraceString(e));
            }
        }
    }


    // ================= 上传 OCR =================

    private void upload(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, baos);

        String base64 = Base64Util.encode(baos.toByteArray());
        TencentUtil.idCardOCR(base64, handler);
    }

    // ================= 身份认证结果解析 =================

    private void parseResult(String json) {
        try {
            Log.e("OCR_RAW", json);

            JSONObject root = new JSONObject(json);
            JSONObject resp = root.getJSONObject("Response");

            // ① 错误判断
            if (resp.has("Error")) {
                JSONObject err = resp.getJSONObject("Error");
                textView.setText(
                        "身份认证失败 ❌\n" +
                                err.optString("Code") + "\n" +
                                err.optString("Message")
                );
                return;
            }

            // ② 使用 Gson 解析 Response
            IdentifyResult result = new com.google.gson.Gson()
                    .fromJson(resp.toString(), IdentifyResult.class);

            // ③ 兜底判断（防止字段为空）
            if (result.getName() == null || result.getId() == null) {
                textView.setText("识别失败：未识别到身份证信息");
                return;
            }

            // ④ 成功回显
            textView.setText(
                    "身份认证成功 ✅\n\n" +
                            "姓名：" + result.getName() + "\n" +
                            "性别：" + result.getSex() + "\n" +
                            "民族：" + result.getNation() + "\n" +
                            "出生日期：" + result.getBirth() + "\n" +
                            "身份证号：" + result.getId() + "\n" +
                            "地址：" + result.getAddress()
            );

        } catch (Exception e) {
            textView.setText("认证结果解析异常");
            Log.e("OCR_PARSE", Log.getStackTraceString(e));
        }
    }


}
