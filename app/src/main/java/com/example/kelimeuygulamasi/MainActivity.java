
package com.example.kelimeuygulamasi;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    // ---- Veri: her kelime {kelime, anlam} ----
    private final ArrayList<String[]> kelimeler = new ArrayList<>();
    private final ArrayList<String> gorunum = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private SharedPreferences prefs;

    // ---- Ekranlar ----
    private View menuLayout, addLayout, startLayout, quizLayout;

    // ---- Menü / Ekle ----
    private TextView tvSayi;
    private EditText etKelime, etAnlam;

    // ---- Başla (kartlar) ----
    private TextView tvSayac, tvKartYazi, tvIpucu;
    private MaterialCardView cardKart;
    private ArrayList<String[]> deste = new ArrayList<>();
    private int kartIndex = 0;
    private boolean arkaYuz = false;

    // ---- Hatırla (quiz) ----
    private TextView tvSkor, tvSoru, tvGeriBildirim;
    private Button btnSecenek1, btnSecenek2, btnSonrakiSoru;
    private final Random random = new Random();
    private String[] dogruKelime;
    private Button dogruButon;
    private boolean cevaplandi = false;
    private int dogruSayi = 0, toplamSoru = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("kelime_defteri", MODE_PRIVATE);

        // Ekranlar
        menuLayout = findViewById(R.id.menuLayout);
        addLayout = findViewById(R.id.addLayout);
        startLayout = findViewById(R.id.startLayout);
        quizLayout = findViewById(R.id.quizLayout);

        // Menü / Ekle
        tvSayi = findViewById(R.id.tvSayi);
        etKelime = findViewById(R.id.etKelime);
        etAnlam = findViewById(R.id.etAnlam);
        ListView listKelimeler = findViewById(R.id.listKelimeler);

        // Başla
        tvSayac = findViewById(R.id.tvSayac);
        tvKartYazi = findViewById(R.id.tvKartYazi);
        tvIpucu = findViewById(R.id.tvIpucu);
        cardKart = findViewById(R.id.cardKart);

        // Quiz
        tvSkor = findViewById(R.id.tvSkor);
        tvSoru = findViewById(R.id.tvSoru);
        tvGeriBildirim = findViewById(R.id.tvGeriBildirim);
        btnSecenek1 = findViewById(R.id.btnSecenek1);
        btnSecenek2 = findViewById(R.id.btnSecenek2);
        btnSonrakiSoru = findViewById(R.id.btnSonrakiSoru);

        yukle();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, gorunum);
        listKelimeler.setAdapter(adapter);
        yenileListe();

        // ---- Menü butonları ----
        findViewById(R.id.btnBasla).setOnClickListener(v -> baslaAc());
        findViewById(R.id.btnHatirla).setOnClickListener(v -> hatirlaAc());
        findViewById(R.id.btnKelimeEkle).setOnClickListener(v -> goster(addLayout));

        // ---- Geri butonları ----
        findViewById(R.id.btnGeriEkle).setOnClickListener(v -> goster(menuLayout));
        findViewById(R.id.btnGeriBasla).setOnClickListener(v -> goster(menuLayout));
        findViewById(R.id.btnGeriQuiz).setOnClickListener(v -> goster(menuLayout));

        // ---- Kelime Ekle ekranı ----
        findViewById(R.id.btnEkle).setOnClickListener(v -> kelimeEkle());
        findViewById(R.id.btnPaket).setOnClickListener(v -> paketYukle());
        listKelimeler.setOnItemLongClickListener((parent, view, position, id) -> {
            kelimeler.remove(position);
            kaydet();
            yenileListe();
            Toast.makeText(this, "Silindi 🗑️", Toast.LENGTH_SHORT).show();
            return true;
        });

        // ---- Başla ekranı ----
        cardKart.setOnClickListener(v -> {
            arkaYuz = !arkaYuz;
            kartiGoster();
        });
        findViewById(R.id.btnOnceki).setOnClickListener(v -> {
            if (kartIndex > 0) {
                kartIndex--;
                arkaYuz = false;
                kartiGoster();
            }
        });
        findViewById(R.id.btnSonraki).setOnClickListener(v -> {
            if (kartIndex < deste.size() - 1) {
                kartIndex++;
                arkaYuz = false;
                kartiGoster();
            } else {
                Toast.makeText(this, "Tur bitti! 🎉", Toast.LENGTH_SHORT).show();
                goster(menuLayout);
            }
        });

        // ---- Hatırla ekranı ----
        btnSecenek1.setOnClickListener(v -> cevapVer(btnSecenek1));
        btnSecenek2.setOnClickListener(v -> cevapVer(btnSecenek2));
        btnSonrakiSoru.setOnClickListener(v -> yeniSoru());

        // Telefonun geri tuşu: menüye döner
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (menuLayout.getVisibility() == View.VISIBLE) {
                    finish();
                } else {
                    goster(menuLayout);
                }
            }
        });

        goster(menuLayout);
    }

    // =================== Ekran değiştirme ===================
    private void goster(View ekran) {
        menuLayout.setVisibility(View.GONE);
        addLayout.setVisibility(View.GONE);
        startLayout.setVisibility(View.GONE);
        quizLayout.setVisibility(View.GONE);
        ekran.setVisibility(View.VISIBLE);
        if (ekran == menuLayout) {
            tvSayi.setText(kelimeler.size() + " kelime");
        }
    }

    // =================== Kelime ekleme ===================
    private void kelimeEkle() {
        String kelime = etKelime.getText().toString().trim();
        String anlam = etAnlam.getText().toString().trim();

        if (kelime.isEmpty() || anlam.isEmpty()) {
            Toast.makeText(this, "Kelime ve anlamı boş olamaz", Toast.LENGTH_SHORT).show();
            return;
        }
        if (varMi(kelime)) {
            Toast.makeText(this, "Bu kelime zaten var", Toast.LENGTH_SHORT).show();
            return;
        }
        kelimeler.add(0, new String[]{kelime, anlam}); // en yeni en üstte
        kaydet();
        yenileListe();
        etKelime.setText("");
        etAnlam.setText("");
        Toast.makeText(this, "Eklendi ✅", Toast.LENGTH_SHORT).show();
    }

    private void paketYukle() {
        int eklenen = 0;
        for (String[] k : KelimeBankasi.TUMU) {
            if (!varMi(k[0])) {
                kelimeler.add(new String[]{k[0], k[1]});
                eklenen++;
            }
        }
        kaydet();
        yenileListe();
        Toast.makeText(this, eklenen + " yeni kelime eklendi 📦", Toast.LENGTH_LONG).show();
    }

    private boolean varMi(String kelime) {
        for (String[] k : kelimeler) {
            if (k[0].equalsIgnoreCase(kelime)) return true;
        }
        return false;
    }

    private void yenileListe() {
        gorunum.clear();
        for (String[] k : kelimeler) {
            gorunum.add(k[0] + "  →  " + k[1]);
        }
        adapter.notifyDataSetChanged();
        tvSayi.setText(kelimeler.size() + " kelime");
    }

    // =================== BAŞLA: kartlar ===================
    private void baslaAc() {
        if (kelimeler.isEmpty()) {
            Toast.makeText(this, "Önce kelime ekle ➕", Toast.LENGTH_SHORT).show();
            return;
        }
        deste = new ArrayList<>(kelimeler);
        Collections.shuffle(deste);
        kartIndex = 0;
        arkaYuz = false;
        kartiGoster();
        goster(startLayout);
    }

    private void kartiGoster() {
        String[] k = deste.get(kartIndex);
        tvSayac.setText((kartIndex + 1) + " / " + deste.size());
        if (arkaYuz) {
            tvKartYazi.setText(k[1]);
            tvIpucu.setText("👆 Kelimeye dönmek için dokun");
            cardKart.setCardBackgroundColor(Color.parseColor("#00C9A7"));
        } else {
            tvKartYazi.setText(k[0]);
            tvIpucu.setText("👆 Anlamı için dokun");
            cardKart.setCardBackgroundColor(Color.parseColor("#FF6F91"));
        }
    }

    // =================== HATIRLA: quiz ===================
    private void hatirlaAc() {
        if (kelimeler.size() < 2) {
            Toast.makeText(this, "En az 2 kelime gerekli", Toast.LENGTH_SHORT).show();
            return;
        }
        dogruSayi = 0;
        toplamSoru = 0;
        goster(quizLayout);
        yeniSoru();
    }

    private void yeniSoru() {
        dogruKelime = kelimeler.get(random.nextInt(kelimeler.size()));

        // Yanlış şık: doğru cevaptan farklı anlamı olan bir kelime
        ArrayList<String[]> adaylar = new ArrayList<>();
        for (String[] k : kelimeler) {
            if (!k[1].equalsIgnoreCase(dogruKelime[1])) adaylar.add(k);
        }
        if (adaylar.isEmpty()) {
            Toast.makeText(this, "Farklı anlamlı kelimeler ekle", Toast.LENGTH_SHORT).show();
            goster(menuLayout);
            return;
        }
        String[] yanlis = adaylar.get(random.nextInt(adaylar.size()));

        cevaplandi = false;
        tvSoru.setText(dogruKelime[0]);
        tvGeriBildirim.setText("");
        btnSonrakiSoru.setVisibility(View.INVISIBLE);

        boolean dogruBirinci = random.nextBoolean();
        btnSecenek1.setText(dogruBirinci ? dogruKelime[1] : yanlis[1]);
        btnSecenek2.setText(dogruBirinci ? yanlis[1] : dogruKelime[1]);
        dogruButon = dogruBirinci ? btnSecenek1 : btnSecenek2;

        renkVer(btnSecenek1, "#7C4DFF");
        renkVer(btnSecenek2, "#7C4DFF");
        skoruGuncelle();
    }

    private void cevapVer(Button secilen) {
        if (cevaplandi) return;
        cevaplandi = true;
        toplamSoru++;

        if (secilen == dogruButon) {
            dogruSayi++;
            renkVer(secilen, "#2ECC71");
            tvGeriBildirim.setText("🎉 Doğru!");
        } else {
            renkVer(secilen, "#E74C3C");
            renkVer(dogruButon, "#2ECC71");
            tvGeriBildirim.setText("😅 Doğrusu: " + dogruKelime[1]);
        }
        skoruGuncelle();
        btnSonrakiSoru.setVisibility(View.VISIBLE);
    }

    private void skoruGuncelle() {
        tvSkor.setText("Skor: " + dogruSayi + " / " + toplamSoru);
    }

    private void renkVer(Button b, String renk) {
        b.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor(renk)));
    }

    // =================== Kaydet / Yükle ===================
    private void kaydet() {
        JSONArray dizi = new JSONArray();
        try {
            for (String[] k : kelimeler) {
                JSONObject o = new JSONObject();
                o.put("w", k[0]);
                o.put("m", k[1]);
                dizi.put(o);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        prefs.edit().putString("liste", dizi.toString()).apply();
    }

    private void yukle() {
        try {
            JSONArray dizi = new JSONArray(prefs.getString("liste", "[]"));
            for (int i = 0; i < dizi.length(); i++) {
                Object ogeObj = dizi.get(i);
                if (ogeObj instanceof JSONObject) {
                    JSONObject o = (JSONObject) ogeObj;
                    kelimeler.add(new String[]{o.getString("w"), o.getString("m")});
                }
                // Eski sürümden kalan düz metin kayıtları atlanır
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }
}