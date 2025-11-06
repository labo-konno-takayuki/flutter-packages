package io.flutter.plugins.videoplayerexample;

import static com.dmm.games.android.flutter.plugin.videoplayer.CustomDefaultRenderersFactory.setIsForceUseSoftwareDecoder;

import android.app.Application;

public class ExampleApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // if use software decoder set true
        setIsForceUseSoftwareDecoder(true);
    }
}
