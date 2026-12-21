package app.organicmaps.search;

import android.content.Context;
import androidx.annotation.NonNull;
import app.organicmaps.MwmApplication;

/** User-selected search provider and the optional self-hosted Photon endpoint. */
public final class SearchProviderSettings
{
  public static final String PREF_PROVIDER = "search_provider";
  public static final String PREF_PHOTON_URL = "photon_search_url";
  public static final String OFFLINE = "offline";
  public static final String PHOTON = "photon";
  public static final String GOOGLE = "google";

  private SearchProviderSettings() {}

  @NonNull
  public static String getSelected(@NonNull Context context)
  {
    final String selected = MwmApplication.prefs(context).getString(PREF_PROVIDER, OFFLINE);
    return PHOTON.equals(selected) || GOOGLE.equals(selected) ? selected : OFFLINE;
  }

  public static void setSelected(@NonNull Context context, @NonNull String provider)
  {
    MwmApplication.prefs(context).edit().putString(PREF_PROVIDER, provider).apply();
  }

  @NonNull
  public static String getPhotonUrl(@NonNull Context context)
  {
    return MwmApplication.prefs(context).getString(PREF_PHOTON_URL, "");
  }

  public static void setPhotonUrl(@NonNull Context context, @NonNull String url)
  {
    final String trimmed = url.trim();
    if (trimmed.isEmpty())
      MwmApplication.prefs(context).edit().remove(PREF_PHOTON_URL).apply();
    else
      MwmApplication.prefs(context).edit().putString(PREF_PHOTON_URL, trimmed).apply();
  }

  @NonNull
  public static String getEffective(@NonNull Context context)
  {
    final String selected = getSelected(context);
    if (GOOGLE.equals(selected) && GoogleMapsDemoKey.get(context).isEmpty())
      return OFFLINE;
    if (PHOTON.equals(selected) && getPhotonUrl(context).isEmpty())
      return OFFLINE;
    return selected;
  }
}
