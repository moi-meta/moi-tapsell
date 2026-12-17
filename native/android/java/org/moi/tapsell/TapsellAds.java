package org.moi.tapsell;

import android.app.Activity;
import android.content.res.Configuration;
import android.view.View;
import android.widget.FrameLayout;
import org.json.JSONException;
import org.json.JSONObject;
import org.moi.scheme.MoiView;
import android.os.Handler;
import android.os.Looper;
import ir.tapsell.mediation.Tapsell;
import ir.tapsell.mediation.ad.AdStateListener;
import ir.tapsell.mediation.ad.request.BannerSize;
import ir.tapsell.mediation.ad.request.RequestResultListener;
import ir.tapsell.mediation.ad.views.banner.BannerContainer;

/** One banner, owned by a keyed moi view. Only ready banners reserve a dock. */
public final class TapsellAds implements MoiView {
    private Activity activity;
    private FrameLayout frame;
    private Channel channel;
    private String unit;
    private long serial;
    private boolean closed, resumed, requested;

    @Override public View mount(Activity owner, Channel sink) {
        activity = owner;
        channel = sink;
        frame = new FrameLayout(owner);
        resize();
        channel.ready(false);
        return frame;
    }
    private void resize() {
        float density = frame.getResources().getDisplayMetrics().density;
        frame.setLayoutParams(new FrameLayout.LayoutParams(
            Math.round(320 * density), Math.round(50 * density)));
    }
    @Override public void configurationChanged(Configuration config) { resize(); }

    @Override public void update(String settings, boolean rtl) {
        try {
            JSONObject data = new JSONObject(settings);
            String next = data.getString("unit");
            long ticket = data.getLong("serial");
            if (next.trim().isEmpty()) { clear(); return; }
            if (!next.equals(unit)) {
                clear();
                unit = next;
                serial = ticket;
                requested = true;
            } else if (ticket > serial) {
                serial = ticket;
                clear();
                requested = true;
            }
            start();
        } catch (JSONException ex) { fail("invalid-settings"); }
    }

    private void start() {
        if (closed || !resumed || !requested) return;
        requested = false;
        try { load(); }
        catch (RuntimeException ex) { fail("load-failed"); }
    }
    private void clear() {
        requested = false;
        channel.ready(false);
        frame.removeAllViews();
        release();
    }
    private void fail(String reason) {
        if (closed) return;
        clear();
        channel.emit("error", reason);
    }
    @Override public void close() {
        closed = true;
        resumed = false;
        clear();
        frame = null;
        activity = null;
    }

    private static boolean initialized;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String response;
    private long generation;

    @Override public void resume() { resumed = true; start(); }
    @Override public void pause() {
        resumed = false;
        if (response != null || pending) {
            clear();
            requested = true;
        }
    }

    private boolean pending;
    private void load() {
        if (!initialized) {
            Tapsell.initialize(activity.getApplicationContext());
            initialized = true;
        }
        long attempt = ++generation;
        pending = true;
        Tapsell.requestBannerAd(unit, BannerSize.BANNER_320_50, new RequestResultListener() {
            @Override public void onSuccess(String id) {
                // Cleanup must run even if the host has invalidated the channel.
                ui.post(() -> {
                    if (closed || generation != attempt || !resumed || !channel.alive()) {
                        Tapsell.destroyBannerAd(id);
                        return;
                    }
                    pending = false;
                    response = id;
                    try {
                        BannerContainer container = new BannerContainer(activity);
                        frame.addView(container);
                        Tapsell.showBannerAd(id, container, activity, new AdStateListener.Banner() {
                            @Override public void onAdImpression() { report("impression"); }
                            @Override public void onAdClicked() { report("clicked"); }
                            @Override public void onAdFailed(String error) { failed(); }
                        });
                        channel.ready(true);
                        channel.emit("loaded", "");
                    } catch (RuntimeException ex) { fail("show-failed"); }
                });
            }
            @Override public void onFailure(String error) { failed(); }
            private void report(String event) {
                channel.onUi(() -> {
                    if (attempt == generation) channel.emit(event, "");
                });
            }
            private void failed() {
                channel.onUi(() -> {
                    if (attempt == generation) fail("banner-failed");
                });
            }
        });
    }
    private void release() {
        generation++;
        pending = false;
        String old = response;
        response = null;
        if (old != null) Tapsell.destroyBannerAd(old);
    }
}
