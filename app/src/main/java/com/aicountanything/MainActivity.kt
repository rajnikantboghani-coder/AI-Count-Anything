
package com.aicountanything

import android.graphics.*
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions

class MainActivity : AppCompatActivity() {

    private lateinit var imageView: ImageView
    private lateinit var overlay: BoxOverlay
    private lateinit var resultText: TextView
    private var bitmap: Bitmap? = null

    private val picker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val stream = contentResolver.openInputStream(it)
            bitmap = BitmapFactory.decodeStream(stream)
            stream?.close()

            imageView.setImageBitmap(bitmap)
            overlay.clearBoxes()
            resultText.text = "Detecting objects..."
            countObjects()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
        }

        val heading = TextView(this).apply {
            text = "AI Count Anything"
            textSize = 26f
            setTextColor(Color.BLACK)
            gravity = android.view.Gravity.CENTER
        }

        val button = Button(this).apply {
            text = "Select Photo"
            setOnClickListener {
                picker.launch("image/*")
            }
        }

        resultText = TextView(this).apply {
            text = "Total Count: 0"
            textSize = 22f
            setTextColor(Color.BLACK)
            gravity = android.view.Gravity.CENTER
        }

        imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        overlay = BoxOverlay(this)

        val frame = FrameLayout(this)
        frame.addView(
            imageView,
            FrameLayout.LayoutParams(-1, -1)
        )
        frame.addView(
            overlay,
            FrameLayout.LayoutParams(-1, -1)
        )

        layout.addView(heading)
        layout.addView(button)
        layout.addView(resultText)
        layout.addView(
            frame,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(layout)
    }

    private fun countObjects() {
        val imageBitmap = bitmap ?: return

        val options = ObjectDetectorOptions.Builder()
            .setDetectorMode(
                ObjectDetectorOptions.SINGLE_IMAGE_MODE
            )
            .enableMultipleObjects()
            .build()

        val detector = ObjectDetection.getClient(options)
        val image = InputImage.fromBitmap(imageBitmap, 0)

        detector.process(image)
            .addOnSuccessListener { objects ->
                overlay.setBoxes(
                    objects.map { it.boundingBox },
                    imageBitmap.width,
                    imageBitmap.height
                )
                resultText.text =
                    "Total Count: ${objects.size}"
                detector.close()
            }
            .addOnFailureListener {
                resultText.text = "Detection failed. Try another photo."
                detector.close()
            }
    }

    class BoxOverlay(context: android.content.Context) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.RED
            style = Paint.Style.STROKE
            strokeWidth = 5f
            textSize = 32f
        }

        private var boxes = listOf<Rect>()
        private var imageWidth = 1
        private var imageHeight = 1

        fun setBoxes(
            newBoxes: List<Rect>,
            width: Int,
            height: Int
        ) {
            boxes = newBoxes
            imageWidth = width
            imageHeight = height
            invalidate()
        }

        fun clearBoxes() {
            boxes = emptyList()
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val scale = minOf(
                width.toFloat() / imageWidth,
                height.toFloat() / imageHeight
            )

            val offsetX = (width - imageWidth * scale) / 2f
            val offsetY = (height - imageHeight * scale) / 2f

            boxes.forEachIndexed { index, box ->
                val left = offsetX + box.left * scale
                val top = offsetY + box.top * scale
                val right = offsetX + box.right * scale
                val bottom = offsetY + box.bottom * scale

                canvas.drawRect(
                    left, top, right, bottom, paint
                )

                paint.style = Paint.Style.FILL
                canvas.drawText(
                    "${index + 1}",
                    left,
                    (top - 8).coerceAtLeast(30f),
                    paint
                )
                paint.style = Paint.Style.STROKE
            }
        }
    }
}
