package app.organicmaps.search;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class PhotonSearchClientTest
{
  @Test
  public void londonSearchReturnsNamedCoordinatesAndSkipsInvalidFeatures() throws Exception
  {
    final String response = "{\"features\":["
                          + "{\"geometry\":{\"coordinates\":[-0.1276,51.5072]},"
                          + "\"properties\":{\"name\":\"London\",\"country\":\"United Kingdom\"}},"
                          + "{\"geometry\":{\"coordinates\":[-81.2453,42.9849]},"
                          + "\"properties\":{\"name\":\"London\",\"country\":\"Canada\"}},"
                          + "{\"geometry\":{\"coordinates\":[999,51]},"
                          + "\"properties\":{\"name\":\"Invalid\"}}]}";

    final OnlineSearchResult[] results = PhotonSearchClient.parseResults(response);

    assertEquals(2, results.length);
    assertEquals("London", results[0].name);
    assertEquals(51.5072, results[0].lat, 0.00001);
    assertEquals(-0.1276, results[0].lon, 0.00001);
    assertEquals("United Kingdom", results[0].description.region);
    assertEquals(42.9849, results[1].lat, 0.00001);
  }
}
