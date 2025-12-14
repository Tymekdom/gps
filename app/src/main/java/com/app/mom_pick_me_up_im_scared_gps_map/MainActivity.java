package com.app.mom_pick_me_up_im_scared_gps_map;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.telephony.SmsManager;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.osmdroid.api.IGeoPoint;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public class MainActivity extends AppCompatActivity implements LocationListener {

    SwipeRefreshLayout swipeRefreshLayout;
    private TextView text_network;
    private TextView text_gps;
    private SmsManager smsManager;
    private static String TAG = "2025";
    private static final int MY_PERMISSION_ACCES_FINE_LOCATION = 1;
    private static final int MY_PERMISSION_ACCES_COARSE_LOCATION = 2;
    private static final int MY_PERMISSION_ACCES_SEND_SMS = 3;
    private TextView bestprovider;
    private TextView longitude;
    private TextView latitude;
    private TextView archivaldata;
    private LocationManager locationManager;
    private Criteria criteria;
    private Location location;
    private String bp;
    private int amount;

    private MapView osm;
    private MapController mapController;


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();

        if(itemId == R.id.sms){
            sendWithSmsManager(location.getLongitude() + " " + location.getLatitude());
        }

        if(itemId == R.id.zapisz_kordy){
            MapView osm = findViewById(R.id.osm);
            Bitmap bitmap = captureMap(osm);
            try {
                saveBitmap(this, bitmap);
                Toast.makeText(this, "Zapisano mape", Toast.LENGTH_SHORT).show();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        if(itemId == R.id.udostepnij_wynik){
            String text = "Lokalizacja:\nSzerokość: " + location.getLatitude() + "\nDługość: " + location.getLongitude();

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, text);
            intent.putExtra(Intent.EXTRA_SUBJECT, "Moja lokalizacja");

            startActivity(Intent.createChooser(intent, "Udostępnij swoją lokalizację"));
        }

        if (item.getItemId() == R.id.weather){
            startActivity(new Intent(this, WeatherActivity.class));
        }

        return super.onOptionsItemSelected(item);
    }

    @SuppressLint({"ClickableViewAccessibility", "SetTextI18n"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.refreshLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setSupportActionBar(findViewById(R.id.toolbar));


        if(ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, MY_PERMISSION_ACCES_FINE_LOCATION);
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, MY_PERMISSION_ACCES_COARSE_LOCATION);
        }
        if(ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.SEND_SMS}, MY_PERMISSION_ACCES_SEND_SMS);
        }

        swipeRefreshLayout = findViewById(R.id.refreshLayout);
        text_network = findViewById(R.id.text_network);
        text_gps = findViewById(R.id.text_gps);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            swipeRefreshLayout.setRefreshing(false);
            boolean connection = isNetworkAvailable();
            if (connection) {
                text_network.setText("internet connect");
                text_network.setTextColor(Color.GREEN);
            } else {
                text_network.setText("no internet");
                text_network.setTextColor(Color.RED);
            }
            boolean gpsAvailable = isGPSAvailable();
            if (gpsAvailable) {
                text_gps.setText("GPS enabled");
                text_gps.setTextColor(Color.GREEN);
            } else {
                text_gps.setText("GPS disabled");
                text_gps.setTextColor(Color.RED);
            }

        });
        swipeRefreshLayout.setColorSchemeColors(Color.YELLOW);

        bestprovider = findViewById(R.id.bestprovider);
        longitude = findViewById(R.id.longitude);
        latitude = findViewById(R.id.latitude);
        archivaldata = findViewById(R.id.archival_data);

        criteria = new Criteria();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);



        String bp = locationManager.getBestProvider(criteria, true);

        if (bp == null || bp.equals("fused")) {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                bp = LocationManager.GPS_PROVIDER;
            } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                bp = LocationManager.NETWORK_PROVIDER;
            }
        }

        this.bp = bp;

        locationManager.requestLocationUpdates(
                bp,
                500,
                0.5f,
                this
        );

        location = locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);

        bestprovider.setText("Best provider: " + bp);
        longitude.setText("Longitude: " + location.getLongitude());
        latitude.setText("Latitude: " + location.getLatitude());
        archivaldata.setText("Mesurement readings:\n\n");
        Log.d(TAG, bp + " " + location.getLongitude() + " " + location.getLatitude());

        osm = findViewById(R.id.osm);
        Context context = getApplicationContext();
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context));

        osm.setTileSource(TileSourceFactory.MAPNIK);
        osm.setBuiltInZoomControls(true);
        osm.setMultiTouchControls(true);

        mapController = (MapController) osm.getController();
        mapController.setZoom(12);

        GeoPoint geoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());

        mapController.setCenter(geoPoint);

        mapController.animateTo(geoPoint);

        addMarkerToMap(geoPoint);

        osm.setMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                Log.i("GPSA", "onScroll()");
                return false;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                Log.i("GPSA", "onZoom()");
                return false;
            }
        });

        osm.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {

                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        swipeRefreshLayout.setEnabled(false);   // Wyłącz odświeżanie gdy dotykasz mapy
                        break;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        swipeRefreshLayout.setEnabled(true);    // Włącz z powrotem gdy puścisz
                        break;
                }
                return false;
            }
        });

    }

    public void addMarkerToMap (GeoPoint center){
        Marker marker = new Marker(osm);
        marker.setPosition(center);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setIcon(getResources().getDrawable(R.drawable.gps));
        osm.getOverlays().clear();
        osm.getOverlays().add(marker);
        osm.invalidate();
        marker.setTitle("My position");
    }

    @Override
    public int checkSelfPermission(String permission) {
        return super.checkSelfPermission(permission);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode){
            case MY_PERMISSION_ACCES_FINE_LOCATION: {
                if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_FINE_LOCATION)
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d(TAG, "Permission ACCESS_FINE_LOCATION was granted" );
                    Toast.makeText(this, "ACCESS_FINE_LOCATION granted", Toast.LENGTH_SHORT).show();
                }else{
                    Log.d(TAG, "Permission ACCESS_FINE_LOCATION was denied" );
                    Toast.makeText(this, "ACCESS_FINE_LOCATION denied", Toast.LENGTH_SHORT).show();
                }
            }
            case MY_PERMISSION_ACCES_COARSE_LOCATION: {
                if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_COARSE_LOCATION)
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d(TAG, "Permission ACCESS_COARSE_LOCATION was granted");
                    Toast.makeText(this, "ACCESS_COARSE_LOCATION granted", Toast.LENGTH_SHORT).show();
                } else {
                    Log.d(TAG, "Permission ACCESS_COARSE_LOCATION was denied");
                    Toast.makeText(this, "ACCESS_COARSE_LOCATION denied", Toast.LENGTH_SHORT).show();
                }
                break;

            }
            default:
                Log.d(TAG, "Another permission");
        }
    }

    public boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm != null) {
            Network network = cm.getActiveNetwork();
            return network != null && cm.getNetworkCapabilities(network) != null;
        }
        return false;
    }

    public boolean isGPSAvailable(){
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        boolean enabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);

        return enabled;
    }

    @Override
    public void onFlushComplete(int requestCode) {
        LocationListener.super.onFlushComplete(requestCode);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onLocationChanged(@NonNull Location location) {
        bp = locationManager.getBestProvider(criteria, true);

        if (bp == null || bp.equals("fused")) {
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                bp = LocationManager.NETWORK_PROVIDER;
            } else if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                bp = LocationManager.GPS_PROVIDER;
            } else {
                Log.e("LOC", "No usable provider");
                return;
            }
        }

        if(ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_DENIED){
            location = locationManager.getLastKnownLocation(bp);
            bestprovider.setText("Best provider: " + bp);
            longitude.setText("Longitude: " + location.getLongitude());
            latitude.setText("Latitude: " + location.getLatitude());
            archivaldata.setText(archivaldata.getText() + " " + location.getLongitude() + " " + location.getLatitude() + "\n");
            amount += 1;
            Log.d(TAG, amount+" pomiar "+bp + " " + location.getLongitude() + " " + location.getLatitude());
        }

    }

    @Override
    public void onLocationChanged(@NonNull List<Location> locations) {
        LocationListener.super.onLocationChanged(locations);
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        LocationListener.super.onProviderDisabled(provider);
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        LocationListener.super.onProviderEnabled(provider);
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {
        LocationListener.super.onStatusChanged(provider, status, extras);
    }

    private void sendWithSmsManager(String text){
        if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED){
            String destinationAddress = "(650) 555-1212";
            if (!destinationAddress.equals("") && !text.equals("")){
                smsManager = SmsManager.getDefault();

                smsManager.sendTextMessage(
                        destinationAddress,
                        null,
                        text,
                        null,
                        null
                );
                Toast.makeText(MainActivity.this, "SMS send", Toast.LENGTH_SHORT).show();
                Log.v(TAG, "Sms send");

            }
        } else {
            Toast.makeText(MainActivity.this, "Permission denied", Toast.LENGTH_SHORT).show();
            Log.v(TAG, "Permission denied");
        }
    }

    public static Bitmap captureMap(MapView mapView) {
        Bitmap bitmap = Bitmap.createBitmap(
                mapView.getWidth(),
                mapView.getHeight(),
                Bitmap.Config.ARGB_8888
        );
        Canvas canvas = new Canvas(bitmap);
        mapView.draw(canvas);
        return bitmap;
    }

    public static void saveBitmap(Context context, Bitmap bitmap) throws IOException {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "mapa_osm_" + System.currentTimeMillis() + ".png");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/OSM");

        Uri uri = context.getContentResolver()
                .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

        OutputStream out = context.getContentResolver().openOutputStream(uri);
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }
}