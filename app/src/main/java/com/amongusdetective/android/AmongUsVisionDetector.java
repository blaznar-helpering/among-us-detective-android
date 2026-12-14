package com.amongusdetective.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.RectF;
import org.json.JSONArray;
import org.json.JSONObject;
import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.task.vision.detector.Detection;
import org.tensorflow.lite.support.label.Category;
import org.tensorflow.lite.task.vision.detector.ObjectDetector;
import java.io.File;
import java.util.List;

/** Executes an imported custom object detector entirely on-device. */
public final class AmongUsVisionDetector {
 private final ObjectDetector detector;
 public AmongUsVisionDetector(Context context, String modelPath) throws Exception {
  File model = new File(modelPath);
  if (!model.isFile() || !model.canRead()) throw new IllegalArgumentException("Imported vision model is missing.");
  ObjectDetector.ObjectDetectorOptions options = ObjectDetector.ObjectDetectorOptions.builder()
    .setMaxResults(20).setScoreThreshold(0.35f).build();
  detector = ObjectDetector.createFromFileAndOptions(context, model.getAbsolutePath(), options);
 }
 public JSONArray detect(Bitmap bitmap) throws Exception {
  TensorImage input = TensorImage.fromBitmap(bitmap);
  List<Detection> results = detector.detect(input);
  JSONArray output = new JSONArray();
  for (Detection item : results) {
   if (item.getCategories() == null || item.getCategories().isEmpty()) continue;
   Category category = item.getCategories().get(0);
   RectF box = item.getBoundingBox();
   output.put(new JSONObject().put("label", category.getLabel()).put("score", category.getScore())
    .put("left", box.left / bitmap.getWidth()).put("top", box.top / bitmap.getHeight())
    .put("right", box.right / bitmap.getWidth()).put("bottom", box.bottom / bitmap.getHeight()));
  }
  return output;
 }
 public void close() { detector.close(); }
}