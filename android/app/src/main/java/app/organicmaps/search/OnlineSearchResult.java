package app.organicmaps.search;

import androidx.annotation.NonNull;
import app.organicmaps.sdk.search.Popularity;
import app.organicmaps.sdk.search.SearchResult;
import app.organicmaps.sdk.util.Distance;

/** A coordinate returned by an online geocoder, without a native search-result index. */
final class OnlineSearchResult extends SearchResult
{
  OnlineSearchResult(@NonNull String name, @NonNull String region, double lat, double lon)
  {
    super(name,
          new Description("", region, new Distance(-1, "", (byte) 0), "© OpenStreetMap contributors", OPEN_NOW_UNKNOWN,
                          0, 0, false),
          lat, lon, new int[] {}, new int[] {}, Popularity.defaultInstance());
  }
}
