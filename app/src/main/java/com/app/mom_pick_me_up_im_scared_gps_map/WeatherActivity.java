package com.app.mom_pick_me_up_im_scared_gps_map;

import android.os.AsyncTask;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class WeatherActivity extends AppCompatActivity {
    TextView textViewCity;
    TextView textViewTemp;
    TextView textViewMaxTemp;
    TextView textViewMinTemp;
    TextView textViewWeatherDesc;
    TextView textViewSunrise;
    TextView textViewSunset;

    String MY_API = "0506e3e50cbf7361ec2b649487ece24e";
    final String CITY = "Torun,pl";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_weather);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activity_weather), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });




        textViewCity = findViewById(R.id.text_city);
        textViewTemp = findViewById(R.id.temperature_text);
        textViewMinTemp = findViewById(R.id.min_temperature);
        textViewMaxTemp = findViewById(R.id.max_temperature);
        textViewWeatherDesc = findViewById(R.id.weather_description);
        textViewSunrise = findViewById(R.id.sunrise);
        textViewSunset = findViewById(R.id.sunset);

        String url =
                "https://api.openweathermap.org/data/2.5/weather?q="
                        + CITY
                        + "&units=metric&appid="
                        + MY_API;

        new WeatherTask().execute(url);

    }

    private String parseValue(String json, String object, String value) {
        try {
            JSONObject obj = new JSONObject(json);
            JSONObject main = obj.getJSONObject(object);
            if (value.equals("temp") || value.equals("temp_min") || value.equals("temp_max")) {
                return main.getDouble(value) + "";
            }
            return main.getLong(value) + "";
        } catch (JSONException e) {
            e.printStackTrace();
            return "Błąd danych";
        }
    }

    private String parseValue(String json, String object, String value, int index) {
        try {
            JSONObject obj = new JSONObject(json);
            JSONArray main = obj.getJSONArray(object);
            JSONObject main1 = main.getJSONObject(index);
            return main1.getString(value);
        } catch (JSONException e) {
            e.printStackTrace();
            return "Błąd danych";
        }
    }

    private class WeatherTask extends AsyncTask<String, Void, String> {

        @Override
        protected String doInBackground(String... args) {
            return HttpRequest.executeGet(args[0]);
        }

        @Override
        protected void onPostExecute(String result) {
            String temperature = parseValue(result, "main", "temp");
            String temperatureMin = parseValue(result, "main", "temp_min");
            String temperatureMax = parseValue(result, "main", "temp_max");
            String weatherDesc = parseValue(result, "weather", "description", 0);
            String sunrise = parseValue(result, "sys", "sunrise");
            String sunset = parseValue(result, "sys", "sunset");
            textViewCity.setText(CITY);
            textViewTemp.setText("Temperatura: " + temperature + " °C");
            textViewMinTemp.setText("Minimalna temperatura: " + temperatureMin + " °C");
            textViewMaxTemp.setText("Maksymalna temperatura: " + temperatureMax + " °C");
            textViewWeatherDesc.setText(weatherDesc);
            textViewSunrise.setText("Wschód: " + unixToHour(Long.parseLong(sunrise)));
            textViewSunset.setText("Zachód: " + unixToHour(Long.parseLong(sunset)));

        }
    }

    private String unixToHour(long unixSeconds) {
        Date date = new Date(unixSeconds * 1000);

        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        sdf.setTimeZone(TimeZone.getDefault());

        return sdf.format(date);
    }

}

