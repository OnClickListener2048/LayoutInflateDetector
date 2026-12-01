package com.watson.detector;

import android.content.Context;
import android.content.res.Resources;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Field;

/**
 * A {@link LayoutInflater.Factory2} that scans every view it creates for
 * delayed-loadable layouts: {@link android.view.ViewStub} and views whose
 * initial visibility is {@code GONE} or {@code INVISIBLE}.
 *
 * <p>Install it on the inflater that will inflate the layout, before the
 * inflation happens. For an Activity, call {@link #install(Context)} with the
 * Activity itself, before {@code setContentView()}.</p>
 */
public class LayoutInflateInterceptor implements LayoutInflater.Factory2 {

    private static final String TAG = "LayoutInflateInterceptor";
    private static final String[] CLASS_PREFIXES = {
            "android.widget.", "android.webkit.", "android.app.", "android.view."
    };

    private final LayoutInflater.Factory2 mOriginalFactory2;
    private final LayoutInflater.Factory mOriginalFactory;
    private final LayoutInflater mInflater;
    private final Context mContext;

    public LayoutInflateInterceptor(Context context, LayoutInflater inflater) {
        mContext = context;
        mInflater = inflater;
        mOriginalFactory2 = readFactory2(inflater);
        mOriginalFactory = mOriginalFactory2 == null ? readFactory(inflater) : null;
    }

    @Nullable
    private static LayoutInflater.Factory2 readFactory2(LayoutInflater inflater) {
        try {
            Field field = LayoutInflater.class.getDeclaredField("mFactory2");
            field.setAccessible(true);
            return (LayoutInflater.Factory2) field.get(inflater);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.e(TAG, "Could not read mFactory2", e);
            return null;
        }
    }

    @Nullable
    private static LayoutInflater.Factory readFactory(LayoutInflater inflater) {
        try {
            Field field = LayoutInflater.class.getDeclaredField("mFactory");
            field.setAccessible(true);
            return (LayoutInflater.Factory) field.get(inflater);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.e(TAG, "Could not read mFactory", e);
            return null;
        }
    }

    @Nullable
    @Override
    public View onCreateView(
            @Nullable View parent,
            @NonNull String name,
            @NonNull Context context,
            @NonNull AttributeSet attrs) {
        View view = null;

        // Keep any existing factory chain intact first.
        if (mOriginalFactory2 != null) {
            view = mOriginalFactory2.onCreateView(parent, name, context, attrs);
        }
        if (view == null && mOriginalFactory != null) {
            view = mOriginalFactory.onCreateView(name, context, attrs);
        }
        // Plain activities have no Factory2 of their own. Without this fallback
        // the inflater would create the view behind our back (through its
        // private factory), and this interceptor would never see it.
        if (view == null) {
            view = createViewFromTag(name, attrs);
        }

        if (view != null) {
            detect(view, context);
        }
        return view;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull String name, @NonNull Context context, @NonNull AttributeSet attrs) {
        return onCreateView(null, name, context, attrs);
    }

    @Nullable
    private View createViewFromTag(String name, AttributeSet attrs) {
        try {
            if (name.indexOf('.') == -1) {
                // Match the prefixes used by PhoneLayoutInflater and
                // LayoutInflater's own default path.
                for (String prefix : CLASS_PREFIXES) {
                    try {
                        View view = mInflater.createView(name, prefix, attrs);
                        if (view != null) {
                            return view;
                        }
                    } catch (ClassNotFoundException ignored) {
                        // Try the next prefix.
                    }
                }
                return null;
            }
            return mInflater.createView(name, null, attrs);
        } catch (ClassNotFoundException e) {
            Log.e(TAG, "Could not create view for " + name, e);
            return null;
        }
    }

    private void detect(View view, Context context) {
        int rootLayoutId = view.getId();
        String rootLayoutResName = "N/A";
        if (rootLayoutId != View.NO_ID) {
            try {
                rootLayoutResName = context.getResources().getResourceEntryName(rootLayoutId);
            } catch (Resources.NotFoundException ignored) {
                // Dynamically generated IDs are not in the resource table.
            }
        } else {
            rootLayoutResName = view.getClass().getSimpleName();
        }
        LayoutDetector.detectDelayedLoadableLayouts(
                mContext, rootLayoutId, rootLayoutResName, view, "Root");
    }

    /**
     * Installs the interceptor on the inflater obtained from {@code context}.
     * Pass the Activity (not the Application) when the Activity's own layout
     * should be scanned, and call this before inflating it.
     */
    public static void install(Context context) {
        LayoutInflater inflater = LayoutInflater.from(context);
        if (inflater.getFactory2() instanceof LayoutInflateInterceptor) {
            return;
        }
        inflater.setFactory2(new LayoutInflateInterceptor(context, inflater));
        Log.d(TAG, "LayoutInflateInterceptor installed for " + context.getClass().getSimpleName());
    }
}
