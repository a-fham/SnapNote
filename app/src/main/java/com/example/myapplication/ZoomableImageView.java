package com.example.myapplication;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.widget.AppCompatImageView;

public class ZoomableImageView extends AppCompatImageView {

    private static final float NORMAL_ZOOM = 1f;
    private static final float MAXIMUM_ZOOM = 5f;
    private static final float QUICK_ZOOM_LEVEL = 2.5f;

    private final Matrix photoPosition = new Matrix();
    private final float[] photoCoordinates = new float[9];

    private ScaleGestureDetector pinchZoomDetector;
    private GestureDetector tapAndSwipeDetector;

    public ZoomableImageView(Context context) {
        super(context); init(context);
    }
    public ZoomableImageView(Context context, AttributeSet attrs) {
        super(context, attrs); init(context);
    }
    public ZoomableImageView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle); init(context);
    }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);

        pinchZoomDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        photoPosition.getValues(photoCoordinates);
                        float currentZoom = photoCoordinates[Matrix.MSCALE_X];
                        float fingerDistance = detector.getScaleFactor();
                        float nextZoom = currentZoom * fingerDistance;
                        
                        if (nextZoom < NORMAL_ZOOM) fingerDistance = NORMAL_ZOOM / currentZoom;
                        if (nextZoom > MAXIMUM_ZOOM) fingerDistance = MAXIMUM_ZOOM / currentZoom;
                        
                        photoPosition.postScale(fingerDistance, fingerDistance, detector.getFocusX(), detector.getFocusY());
                        keepImageInBounds();
                        setImageMatrix(photoPosition);
                        return true;
                    }
                });

        tapAndSwipeDetector = new GestureDetector(context,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDown(MotionEvent e) { return true; }

                    @Override
                    public boolean onScroll(MotionEvent e1, MotionEvent e2,
                                           float scrollX, float scrollY) {

                        if (getCurrentZoom() > NORMAL_ZOOM + 0.05f) {
                            photoPosition.postTranslate(-scrollX, -scrollY);
                            keepImageInBounds();
                            setImageMatrix(photoPosition);
                        }
                        return true;
                    }

                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        float currentZoom = getCurrentZoom();
                        float targetZoom = (currentZoom > NORMAL_ZOOM + 0.3f) ? NORMAL_ZOOM : QUICK_ZOOM_LEVEL;
                        playZoomAnimation(targetZoom, e.getX(), e.getY());
                        return true;
                    }
                });
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (getDrawable() != null) resetImageToCenter();
    }

    @Override
    public void setImageBitmap(Bitmap bitmapImage) {
        super.setImageBitmap(bitmapImage);
        post(() -> { if (getWidth() > 0) resetImageToCenter(); });
    }

    public void resetZoom() {
        post(this::resetImageToCenter);
    }

    private void resetImageToCenter() {
        if (getDrawable() == null || getWidth() == 0 || getHeight() == 0) return;
        int imageWidth = getDrawable().getIntrinsicWidth();
        int imageHeight = getDrawable().getIntrinsicHeight();
        float calculatedZoom = Math.min((float) getWidth() / imageWidth, (float) getHeight() / imageHeight);
        float centerX = (getWidth()  - imageWidth * calculatedZoom) / 2f;
        float centerY = (getHeight() - imageHeight * calculatedZoom) / 2f;
        
        photoPosition.reset();
        photoPosition.setScale(calculatedZoom, calculatedZoom);
        photoPosition.postTranslate(centerX, centerY);
        setImageMatrix(photoPosition);
    }

    private void keepImageInBounds() {
        if (getDrawable() == null) return;
        photoPosition.getValues(photoCoordinates);
        float currentZoom = photoCoordinates[Matrix.MSCALE_X];
        float locationX = photoCoordinates[Matrix.MTRANS_X];
        float locationY = photoCoordinates[Matrix.MTRANS_Y];
        float actualImageWidth = getDrawable().getIntrinsicWidth()  * currentZoom;
        float actualImageHeight = getDrawable().getIntrinsicHeight() * currentZoom;
        float screenWidth = getWidth();
        float screenHeight = getHeight();
        
        locationX = (actualImageWidth <= screenWidth) ? (screenWidth - actualImageWidth) / 2f : Math.min(0f, Math.max(screenWidth - actualImageWidth, locationX));
        locationY = (actualImageHeight <= screenHeight) ? (screenHeight - actualImageHeight) / 2f : Math.min(0f, Math.max(screenHeight - actualImageHeight, locationY));
        
        photoCoordinates[Matrix.MTRANS_X] = locationX;
        photoCoordinates[Matrix.MTRANS_Y] = locationY;
        photoPosition.setValues(photoCoordinates);
    }

    private float getCurrentZoom() {
        photoPosition.getValues(photoCoordinates);
        return photoCoordinates[Matrix.MSCALE_X];
    }

    private void playZoomAnimation(float targetZoom, float tapX, float tapY) {
        float startZoom = getCurrentZoom();
        final float[] previousZoom = {startZoom};
        ValueAnimator zoomAnimator = ValueAnimator.ofFloat(startZoom, targetZoom);
        zoomAnimator.setDuration(250);
        zoomAnimator.setInterpolator(new DecelerateInterpolator());
        zoomAnimator.addUpdateListener(animator -> {
            float newZoomStep = (float) animator.getAnimatedValue();
            float zoomDistance = newZoomStep / previousZoom[0]; 
            previousZoom[0] = newZoomStep;
            
            photoPosition.postScale(zoomDistance, zoomDistance, tapX, tapY);
            keepImageInBounds();
            setImageMatrix(photoPosition);
        });
        zoomAnimator.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        pinchZoomDetector.onTouchEvent(event);
        if (!pinchZoomDetector.isInProgress()) {
            tapAndSwipeDetector.onTouchEvent(event);
        }

        boolean isZoomedIn = getCurrentZoom() > NORMAL_ZOOM + 0.05f;
        boolean hasMultipleFingers = event.getPointerCount() > 1;

        if (getParent() != null) {
            getParent().requestDisallowInterceptTouchEvent(isZoomedIn || hasMultipleFingers);
        }

        return true;
    }
}
