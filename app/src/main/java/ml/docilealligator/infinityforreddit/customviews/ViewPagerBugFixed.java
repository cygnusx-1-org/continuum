package ml.docilealligator.infinityforreddit.customviews;

import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.ViewPager;

public class ViewPagerBugFixed extends ViewPager {
    private boolean vertical;

    public ViewPagerBugFixed(@NonNull Context context) {
        super(context);
    }

    public ViewPagerBugFixed(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    /**
     * Stacks the pages top to bottom, so a page change slides up or down. The pager then leaves
     * every touch alone: whoever turns this on changes the page itself, on seeing a swipe.
     */
    public void setVertical(boolean vertical) {
        this.vertical = vertical;
        setPageTransformer(false, vertical ? ViewPagerBugFixed::stack : null);
    }

    private static void stack(View page, float position) {
        page.setTranslationX(page.getWidth() * -position);
        page.setTranslationY(page.getHeight() * position);
    }

    /**
     * The transformer only runs on a scroll, which can come before a new or resized page has been
     * laid out, so the pages are stacked again once they are where they will be.
     */
    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!vertical) {
            return;
        }
        for (int i = 0; i < getChildCount(); i++) {
            View page = getChildAt(i);
            stack(page, (page.getLeft() - getScrollX()) / (float) getWidth());
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (vertical) {
            return false;
        }
        try {
            return super.onTouchEvent(ev);
        } catch (IllegalArgumentException ignore) {
            Log.d("ViewPagerBugFixed", "onTouchEvent: ignoring IllegalArgumentException", ignore);
        }

        return false;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (vertical) {
            return false;
        }
        try {
            return super.onInterceptTouchEvent(ev);
        } catch (IllegalArgumentException ignore) {
            Log.d("ViewPagerBugFixed", "onInterceptTouchEvent: ignoring IllegalArgumentException", ignore);
        }

        return false;
    }
}
