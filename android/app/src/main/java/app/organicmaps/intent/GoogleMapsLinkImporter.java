package app.organicmaps.intent;

import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import app.organicmaps.MwmActivity;
import app.organicmaps.R;
import app.organicmaps.sdk.Framework;
import app.organicmaps.sdk.bookmarks.data.MapObject;
import app.organicmaps.sdk.routing.RoutingController;
import app.organicmaps.sdk.search.SearchEngine;
import app.organicmaps.widget.placepage.PlacePageViewModel;
import java.util.concurrent.atomic.AtomicInteger;

/** Opens a pasted Google Maps link as a map point or pending route point. */
public final class GoogleMapsLinkImporter
{
  private static final AtomicInteger OPEN_GENERATION = new AtomicInteger();

  private GoogleMapsLinkImporter() {}

  public static void open(@NonNull MwmActivity activity, @NonNull String text)
  {
    final int generation = OPEN_GENERATION.incrementAndGet();
    final String url = GoogleMapsLink.extractUrl(text);
    if (url == null)
    {
      Toast.makeText(activity, R.string.google_maps_link_invalid, Toast.LENGTH_LONG).show();
      return;
    }
    final GoogleMapsLink.Point direct = GoogleMapsLink.parse(url);
    if (direct != null)
    {
      showPoint(activity, direct);
      return;
    }

    new Thread(() -> {
      GoogleMapsLink.Point resolved = null;
      try
      {
        resolved = GoogleMapsLink.resolve(url);
      }
      catch (Exception ignored)
      {
        // A short link may be unavailable offline or resolve to an unsupported format.
      }
      final GoogleMapsLink.Point point = resolved;
      activity.runOnUiThread(() -> {
        if (generation != OPEN_GENERATION.get() || activity.isFinishing() || activity.isDestroyed())
          return;
        if (point == null)
          Toast.makeText(activity, R.string.google_maps_link_unavailable, Toast.LENGTH_LONG).show();
        else
          showPoint(activity, point);
      });
    }, "GoogleMapsLinkResolver").start();
  }

  private static void showPoint(@NonNull MwmActivity activity, @NonNull GoogleMapsLink.Point point)
  {
    SearchEngine.INSTANCE.cancelInteractiveSearch();
    activity.forceCloseSearchFragment();
    final RoutingController routing = RoutingController.get();
    if (routing.isWaitingPoiPick())
    {
      routing.onPoiSelected(MapObject.createMapObject(MapObject.API_POINT, point.name, "", point.lat, point.lon));
      if (routing.getStartPoint() == null || routing.getEndPoint() == null)
        Framework.nativeSetViewportCenter(point.lat, point.lon, 16);
      return;
    }
    Framework.nativeStopLocationFollow();
    Framework.nativeSetViewportCenter(point.lat, point.lon, 16);
    new ViewModelProvider(activity)
        .get(PlacePageViewModel.class)
        .setMapObject(MapObject.createMapObject(MapObject.API_POINT, point.name, "", point.lat, point.lon));
  }
}
