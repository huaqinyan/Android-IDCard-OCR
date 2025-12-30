package com.example.identityapplication;

import android.os.Handler;

import okhttp3.*;

import org.json.JSONObject;

import java.io.IOException;

public class TencentUtil {

    private static final String HOST = "ocr.tencentcloudapi.com";
    private static final String URL = "https://" + HOST;

    public static void idCardOCR(String base64, Handler handler) {

        try {
            //  业务参数
            JSONObject body = new JSONObject();
            body.put("ImageBase64", base64);
            body.put("CardSide", "FRONT");

            String payload = body.toString();

            // 当前时间戳（秒）
            long timestamp = System.currentTimeMillis() / 1000;

            // 生成 V3 签名
            String authorization = SignUtil.getAuthorization(payload, timestamp);

            //  构造请求
            Request request = new Request.Builder()
                    .url(URL)
                    .post(RequestBody.create(
                            payload,
                            MediaType.parse("application/json; charset=utf-8")
                    ))
                    .addHeader("Authorization", authorization)
                    .addHeader("Content-Type", "application/json; charset=utf-8")
                    .addHeader("Host", HOST)
                    .addHeader("X-TC-Action", "IDCardOCR")
                    .addHeader("X-TC-Version", "2018-11-19")
                    .addHeader("X-TC-Region", "ap-beijing")
                    .addHeader("X-TC-Timestamp", String.valueOf(timestamp)) // 关键
                    .build();

            // 发送请求
            OkHttpClient client = new OkHttpClient();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    handler.sendEmptyMessage(500);
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    String res = response.body().string();
                    handler.obtainMessage(200, res).sendToTarget();
                }
            });

        } catch (Exception e) {
            handler.sendEmptyMessage(500);
        }
    }
}