package app.organicmaps.intent;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Application;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class GoogleMapsLinkTest
{
  @Test
  public void placePinWinsOverMapCenter()
  {
    final GoogleMapsLink.Point point = GoogleMapsLink.parse(
        "https://www.google.com/maps/place/Big+Ben/@51.5000,-0.1200,17z/data=!3d51.5007292!4d-0.1246254");
    assertNotNull(point);
    assertEquals("Big Ben", point.name);
    assertEquals(51.5007292, point.lat, 0.0000001);
    assertEquals(-0.1246254, point.lon, 0.0000001);
  }

  @Test
  public void extractsCoordinateQueryFromSharedText()
  {
    final String link =
        GoogleMapsLink.extractUrl("London\nhttps://www.google.com/maps/search/?api=1&query=51.5072%2C-0.1276");
    assertNotNull(link);
    final GoogleMapsLink.Point point = GoogleMapsLink.parse(link);
    assertNotNull(point);
    assertEquals(51.5072, point.lat, 0.000001);
    assertEquals(-0.1276, point.lon, 0.000001);
  }

  @Test
  public void rejectsInvalidCoordinatesAndOtherHosts()
  {
    assertNull(GoogleMapsLink.parse("https://www.google.com/maps?q=91,20"));
    assertNull(GoogleMapsLink.extractUrl("https://google.com.evil.example/maps?q=51,0"));
    assertNull(GoogleMapsLink.parse("https://maps.app.goo.gl/short-code"));
  }
}
