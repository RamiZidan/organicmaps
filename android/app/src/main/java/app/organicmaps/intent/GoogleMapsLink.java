package app.organicmaps.intent;

import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Converts a shared Google Maps link to a WGS84 point without a Places API key. */
final class GoogleMapsLink
{
  private static final Pattern URL = Pattern.compile("https://[^\\s<>]+", Pattern.CASE_INSENSITIVE);
  private static final Pattern PAIR = Pattern.compile("(-?\\d{1,3}(?:\\.\\d+)?),(-?\\d{1,3}(?:\\.\\d+)?)");
  private static final Pattern PLACE = Pattern.compile("!3d(-?\\d+(?:\\.\\d+)?)!4d(-?\\d+(?:\\.\\d+)?)");
  private static final int MAX_REDIRECTS = 5;

  static final class Point
  {
    final double lat;
    final double lon;
    @NonNull final String name;

    Point(double lat, double lon, @NonNull String name)
    {
      this.lat = lat;
      this.lon = lon;
      this.name = name;
    }
  }

  private GoogleMapsLink() {}

  @Nullable
  static String extractUrl(@Nullable String text)
  {
    if (text == null)
      return null;
    final Matcher matcher = URL.matcher(text);
    while (matcher.find())
    {
      final String candidate = matcher.group().replaceAll("[.,)]+$", "");
      if (isGoogleMapsUrl(Uri.parse(candidate)))
        return candidate;
    }
    return null;
  }

  private static boolean isGoogleMapsHost(@Nullable String host)
  {
    if (host == null)
      return false;
    final String lower = host.toLowerCase(java.util.Locale.ROOT);
    return lower.equals("maps.app.goo.gl") || lower.equals("goo.gl") || lower.equals("google.com")
        || lower.endsWith(".google.com") || lower.equals("google.co.uk") || lower.endsWith(".google.co.uk")
        || lower.equals("google.com.sa") || lower.endsWith(".google.com.sa");
  }

  private static boolean isGoogleMapsUrl(@NonNull Uri uri)
  {
    if (!"https".equalsIgnoreCase(uri.getScheme()) || !isGoogleMapsHost(uri.getHost()))
      return false;
    final String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
    final String path = uri.getPath();
    if (host.equals("maps.app.goo.gl") || host.startsWith("maps.google."))
      return true;
    if (host.equals("goo.gl"))
      return path != null && path.startsWith("/maps/");
    return path != null && (path.equals("/maps") || path.startsWith("/maps/"));
  }

  @Nullable
  static Point parse(@NonNull String url)
  {
    final Uri uri = Uri.parse(url);
    if (!isGoogleMapsUrl(uri))
      return null;
    final String name = getName(uri);
    final String data = uri.getEncodedPath() == null ? "" : uri.getEncodedPath();
    final Matcher place = PLACE.matcher(data);
    Point result = null;
    while (place.find())
      result = point(place.group(1), place.group(2), name);
    if (result != null)
      return result;

    for (String parameter : new String[] {"query", "q", "ll", "destination", "daddr"})
    {
      final String value = uri.getQueryParameter(parameter);
      if (value == null)
        continue;
      final Matcher pair = PAIR.matcher(value);
      if (pair.find())
      {
        result = point(pair.group(1), pair.group(2), name);
        if (result != null)
          return result;
      }
    }

    final Matcher pathPair = PAIR.matcher(data);
    if (data.contains("/place/") && pathPair.find())
    {
      result = point(pathPair.group(1), pathPair.group(2), name);
      if (result != null)
        return result;
    }
    final int at = data.indexOf('@');
    if (at >= 0)
    {
      final Matcher center = PAIR.matcher(data.substring(at + 1));
      if (center.find())
        return point(center.group(1), center.group(2), name);
    }
    return null;
  }

  @NonNull
  private static String getName(@NonNull Uri uri)
  {
    final String path = uri.getEncodedPath();
    if (path == null)
      return "Google Maps location";
    final int place = path.indexOf("/place/");
    if (place < 0)
      return "Google Maps location";
    final String tail = path.substring(place + 7);
    final String slug = tail.split("/", 2)[0];
    if (slug.isEmpty() || PAIR.matcher(slug).matches())
      return "Google Maps location";
    return Uri.decode(slug).replace('+', ' ');
  }

  @Nullable
  private static Point point(@NonNull String latitude, @NonNull String longitude, @NonNull String name)
  {
    try
    {
      final double lat = Double.parseDouble(latitude);
      final double lon = Double.parseDouble(longitude);
      return Double.isFinite(lat) && Double.isFinite(lon) && Math.abs(lat) <= 90 && Math.abs(lon) <= 180
          ? new Point(lat, lon, name) : null;
    }
    catch (NumberFormatException ignored)
    {
      return null;
    }
  }

  @Nullable
  static Point resolve(@NonNull String url) throws IOException
  {
    String current = url;
    for (int i = 0; i <= MAX_REDIRECTS; i++)
    {
      final Point point = parse(current);
      if (point != null)
        return point;
      final Uri uri = Uri.parse(current);
      if (!isGoogleMapsUrl(uri))
        return null;
      final HttpURLConnection connection = (HttpURLConnection) new URL(current).openConnection();
      connection.setInstanceFollowRedirects(false);
      connection.setConnectTimeout(4000);
      connection.setReadTimeout(4000);
      try
      {
        final int status = connection.getResponseCode();
        if (status < 300 || status >= 400)
          return null;
        final String location = connection.getHeaderField("Location");
        if (location == null)
          return null;
        current = new URL(new URL(current), location).toString();
      }
      finally
      {
        connection.disconnect();
      }
    }
    return null;
  }
}
