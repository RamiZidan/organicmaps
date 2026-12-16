package app.organicmaps.search;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Small Photon adapter. The endpoint is supplied by the app build and may be self-hosted. */
final class PhotonSearchClient
{
  interface Callback
  {
    void onResults(@Nullable OnlineSearchResult[] results);
  }

  private static final int MAX_RESPONSE_BYTES = 256 * 1024;
  private final ThreadPoolExecutor mExecutor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                                                                      new LinkedBlockingQueue<>());
  @Nullable
  private Future<?> mPending;
  private final Handler mMainHandler = new Handler(Looper.getMainLooper());
  @NonNull
  private final String mEndpoint;

  PhotonSearchClient(@NonNull String endpoint)
  {
    mEndpoint = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
  }

  void search(@NonNull String query, @NonNull String language, boolean hasLocation, double lat, double lon,
              @NonNull Callback callback)
  {
    if (mPending != null)
      mPending.cancel(true);
    mExecutor.purge();
    mPending = mExecutor.submit(() -> {
      OnlineSearchResult[] results = null;
      try
      {
        String url = mEndpoint + "/api?q=" + URLEncoder.encode(query, "UTF-8") + "&limit=10";
        if (!language.isEmpty())
          url += "&lang=" + URLEncoder.encode(language.substring(0, Math.min(2, language.length())), "UTF-8");
        if (hasLocation)
          url += "&lat=" + lat + "&lon=" + lon;
        final HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(4000);
        connection.setReadTimeout(4000);
        try
        {
          if (connection.getResponseCode() == HttpURLConnection.HTTP_OK)
          {
            try (InputStream input = connection.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream())
            {
              final byte[] buffer = new byte[4096];
              int count;
              while ((count = input.read(buffer)) != -1)
              {
                if (output.size() + count > MAX_RESPONSE_BYTES)
                  throw new IllegalStateException("Photon response too large");
                output.write(buffer, 0, count);
              }
              results = parseResults(new String(output.toByteArray(), StandardCharsets.UTF_8));
            }
          }
        }
        finally
        {
          connection.disconnect();
        }
      }
      catch (Exception ignored)
      {
        // Offline search remains visible when the optional service is unavailable.
      }
      final OnlineSearchResult[] delivered = results;
      if (!Thread.currentThread().isInterrupted())
        mMainHandler.post(() -> callback.onResults(delivered));
    });
  }

  void close()
  {
    mExecutor.shutdownNow();
  }

  static OnlineSearchResult[] parseResults(@NonNull String json) throws JSONException
  {
    final JSONArray features = new JSONObject(json).optJSONArray("features");
    if (features == null)
      return new OnlineSearchResult[] {};
    final List<OnlineSearchResult> results = new ArrayList<>();
    for (int i = 0; i < features.length(); i++)
    {
      final JSONObject feature = features.optJSONObject(i);
      if (feature == null)
        continue;
      final JSONObject properties = feature.optJSONObject("properties");
      final JSONObject geometry = feature.optJSONObject("geometry");
      final JSONArray coordinates = geometry == null ? null : geometry.optJSONArray("coordinates");
      if (properties == null || coordinates == null || coordinates.length() < 2)
        continue;
      final String name = properties.optString("name", "");
      final double lon = coordinates.optDouble(0, Double.NaN);
      final double lat = coordinates.optDouble(1, Double.NaN);
      if (name.isEmpty() || !Double.isFinite(lat) || !Double.isFinite(lon) || Math.abs(lat) > 90 || Math.abs(lon) > 180)
        continue;
      String region = properties.optString("city", "");
      final String country = properties.optString("country", "");
      if (!country.isEmpty() && !country.equals(region))
        region = region.isEmpty() ? country : region + ", " + country;
      results.add(new OnlineSearchResult(name, region, lat, lon));
    }
    return results.toArray(new OnlineSearchResult[0]);
  }
}
