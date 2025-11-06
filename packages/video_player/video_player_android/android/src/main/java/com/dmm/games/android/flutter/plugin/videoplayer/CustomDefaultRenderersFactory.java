package com.dmm.games.android.flutter.plugin.videoplayer;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.os.Handler;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer;
import androidx.media3.exoplayer.video.VideoRendererEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@SuppressLint("UnsafeOptInUsageError")
public class CustomDefaultRenderersFactory extends DefaultRenderersFactory {
    @Keep
    private static boolean isForceUseSoftwareDecoder = false;

    @Keep
    public static void setIsForceUseSoftwareDecoder(boolean value) {
        isForceUseSoftwareDecoder = value;
    }

    public CustomDefaultRenderersFactory(Context context) {
        super(context);
    }

    private static boolean isSoftwareDecoder(MediaCodecInfo info) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { // API 29+
            return info.softwareOnly;
        } else {
            String name = info.name.toLowerCase(Locale.US);
            // Heuristic approximation for older API levels
            // Codecs starting with "OMX.google." or "c2.android." are generally software
            if (name.startsWith("omx.google.") || name.startsWith("c2.android.")) {
                return true;
            }
            // Also, codecs not starting with "OMX." or "c2." are often software
            return !name.startsWith("omx.") && !name.startsWith("c2.");
        }
    }

    @Override
    protected void buildVideoRenderers(
            @NonNull Context context,
            @ExtensionRendererMode int extensionRendererMode,
            @NonNull MediaCodecSelector mediaCodecSelector,
            boolean enableDecoderFallback,
            @NonNull Handler eventHandler,
            @NonNull VideoRendererEventListener eventListener,
            long allowedVideoJoiningTimeMs,
            @NonNull ArrayList<Renderer> out) {
        // isForceUseSoftwareDecoderがfalseの場合はDefaultRenderersFactoryの実装をそのまま使う
        if (!isForceUseSoftwareDecoder) {
            super.buildVideoRenderers(context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    eventHandler,
                    eventListener,
                    allowedVideoJoiningTimeMs,
                    out);
            return;
        }

        // ハードウェアデコーダーをブロック/除外するカスタムMediaCodecSelectorを作成
        MediaCodecSelector customMediaCodecSelector = (mimeType, requiresSecureDecoder, requiresTunnelingDecoder) -> {
            // ここでカスタムのデコーダー選択ロジックを実装します。
            // 例: ハードウェアデコーダーでないデコーダーのみを返す、または特定のソフトウェアデコーダーを優先する。

            // 標準のセレクターを使用してデコーダーのリストを取得
            List<MediaCodecInfo> decoderInfos = MediaCodecSelector.DEFAULT.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder);
            List<MediaCodecInfo> filteredInfos = new ArrayList<>();

            for (MediaCodecInfo info : decoderInfos) {
                // 以前のバージョンでは、名前ベースで除外する方法などを検討する必要がある
                // 確実な方法はないため、このケースではカスタムセレクターを慎重に実装する必要があります。
                // (例: 'omx.google.' や 'OMX.google.' で始まるものはソフトウェアデコーダーであることが多い)
                if (isSoftwareDecoder(info)) {
                    filteredInfos.add(info);
                }
            }

            // ソフトウェアデコーダーが一件もなかった場合にはフォールバックとしてDEFAULTのデコーダーをそのまま設定する
            if (filteredInfos.isEmpty()) {
                filteredInfos = decoderInfos;
            }

            return filteredInfos;
        };

        // CustomMediaCodecSelector を使用して VideoRenderer を作成
        // enableDecoderFallback を false に設定すると、ソフトウェアデコーダーへのフォールバックを防ぐこともできますが、
        // 今回はカスタムセレクターでハードウェアデコーダーを最初から避けています。
        out.add(
                new MediaCodecVideoRenderer(
                        context,
                        customMediaCodecSelector,
                        allowedVideoJoiningTimeMs,
                        eventHandler,
                        eventListener,
                        /* allowedPixelMismatch= */ 0
                )
        );
    }
}