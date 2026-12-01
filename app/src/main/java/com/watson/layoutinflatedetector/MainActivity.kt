package com.watson.layoutinflatedetector

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.watson.detector.DelayedLoadableLayoutInfo
import com.watson.detector.LayoutDetector
import com.watson.detector.LayoutInflateInterceptor
import com.watson.layoutinflatedetector.ui.theme.LayoutInflateDetectorTheme

private const val TAG = "LayoutInflateDetectorDemo"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Install before inflating: the interceptor only sees layouts inflated
        // after setFactory2().
        LayoutInflateInterceptor.install(this)
        val demoRoot = layoutInflater.inflate(R.layout.demo_delayed, null)
        if (LayoutDetector.getDetectedLayouts().isEmpty()) {
            // Plain activities do not always give the interceptor a factory to
            // chain to. Scanning the inflated tree directly keeps the demo
            // useful and also shows the detector API on its own.
            Log.d(TAG, "Interceptor saw nothing; scanning the inflated tree directly")
            LayoutDetector.detectDelayedLoadableLayouts(
                this,
                R.layout.demo_delayed,
                "demo_delayed",
                demoRoot,
                "Root",
            )
        }

        val detected = LayoutDetector.getDetectedLayouts().toList()
        detected.forEach { Log.d(TAG, it.toString()) }
        Log.d(TAG, "Detected ${detected.size} delayed-loadable view(s)")

        enableEdgeToEdge()
        setContent {
            LayoutInflateDetectorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DetectionReport(
                        detected = detected,
                        modifier = Modifier
                            .padding(innerPadding)
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}

@Composable
fun DetectionReport(detected: List<DelayedLoadableLayoutInfo>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Detected ${detected.size} delayed-loadable view(s)",
            style = MaterialTheme.typography.titleMedium,
        )
        if (detected.isEmpty()) {
            Text("Nothing detected. Check Logcat tag $TAG for details.")
        } else {
            detected.forEach { info ->
                Text(info.toString(), style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(
            text = "The demo layout contains one ViewStub and one GONE view.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DetectionReportPreview() {
    LayoutInflateDetectorTheme {
        DetectionReport(detected = emptyList(), modifier = Modifier.padding(16.dp))
    }
}
