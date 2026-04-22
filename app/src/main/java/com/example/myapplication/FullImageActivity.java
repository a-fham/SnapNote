package com.example.myapplication;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;


public class FullImageActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_full_image);

        ViewPager2 viewPager      = findViewById(R.id.fullImageViewPager);
        TextView   pageIndicator  = findViewById(R.id.fullImagePageIndicator);
        TextView   closeButton    = findViewById(R.id.fullImageCloseButton);
        TextView   hintChip       = findViewById(R.id.fullImageHintChip);

        
        ArrayList<String> imagePaths = getIntent().getStringArrayListExtra("imagePaths");
        int startIndex = getIntent().getIntExtra("startIndex", 0);

        
        if (imagePaths == null || imagePaths.isEmpty()) {
            finish();
            return;
        }

        
        FullImagePagerAdapter adapter = new FullImagePagerAdapter(imagePaths);
        viewPager.setAdapter(adapter);
        viewPager.setCurrentItem(startIndex, false );

        
        final int total = imagePaths.size();
        pageIndicator.setText((startIndex + 1) + " / " + total);

        
        if (total == 1) {
            pageIndicator.setVisibility(View.GONE);
            hintChip.setText("Pinch to zoom  •  Double-tap to toggle");
        }

        
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                pageIndicator.setText((position + 1) + " / " + total);

                if (hintChip.getVisibility() == View.VISIBLE) {
                    hintChip.animate()
                            .alpha(0f)
                            .setDuration(400)
                            .withEndAction(() -> hintChip.setVisibility(View.GONE))
                            .start();
                }
            }
        });

        
        closeButton.setOnClickListener(v -> finish());
    }
}
