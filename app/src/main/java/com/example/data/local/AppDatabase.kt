package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BlockedIpEntity
import com.example.data.model.ChannelEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.PopupMessageEntity
import com.example.data.model.UserProfileEntity
import com.example.data.model.WatchLogEntity

@Database(
    entities = [
        ChannelEntity::class,
        UserProfileEntity::class,
        WatchLogEntity::class,
        ChatMessageEntity::class,
        PopupMessageEntity::class,
        BlockedIpEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun channelDao(): ChannelDao
    abstract fun userDao(): UserDao
    abstract fun watchLogDao(): WatchLogDao
    abstract fun chatDao(): ChatDao
    abstract fun popupDao(): PopupDao
    abstract fun blockedIpDao(): BlockedIpDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "markoking_tv.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}

object DefaultChannelsSeed {
    fun getAll(): List<ChannelEntity> = listOf(
        // JAZZ TV CHANNELS
        ChannelEntity("ch_ptv_sports", "PTV Sports", "jazz_tv", "sports", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/1750321954030.webp?id=31", fastLink = "https://cdn22lhr.tamashaweb.com:8087/jazzauth/PTVSports-abr/playlist.m3u8", sortOrder = 1),
        ChannelEntity("ch_tensports_hd", "Ten Sports HD", "jazz_tv", "sports", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/ten-sports-hd-logo.webp?id=64", fastLink = "https://cdn07isb.tamashaweb.com:8087/YlUHeDQb7a/157-3H/playlist.m3u8", sortOrder = 2),
        ChannelEntity("ch_epl", "EPL Sports", "jazz_tv", "sports", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/TMSH-1724158879315.webp?id=28", fastLink = "https://cdn06khi.tamashaweb.com:8087/YlUHeDQb7a/EPL-A-abr/playlist.m3u8", sortOrder = 3),
        ChannelEntity("ch_eurosport", "Eurosport", "jazz_tv", "sports", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/1686912440-logo.webp?id=37", fastLink = "https://cdn22lhr.tamashaweb.com:8087/jazzauth/Eurosport-abr/playlist.m3u8", sortOrder = 4),
        ChannelEntity("ch_geo_news", "Geo News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/geo-news-live.webp?id=80", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/geoNews-abr/playlist.m3u8", sortOrder = 5),
        ChannelEntity("ch_ary_news", "ARY News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/1684242189-logo.webp?id=58", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/ARYnews-abr/playlist.m3u8", sortOrder = 6),
        ChannelEntity("ch_hum_news", "HUM News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/HUM-News-Channel-logo.webp?id=84", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/humnews-abr/playlist.m3u8", sortOrder = 7),
        ChannelEntity("ch_samaa_tv", "Samaa TV", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/samaa-tv-live.webp?id=13", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/samaaTV-abr/playlist.m3u8", sortOrder = 8),
        ChannelEntity("ch_bol_news", "Bol News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/bol-news-live.webp?id=87", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/BolNews-abr/playlist.m3u8", sortOrder = 9),
        ChannelEntity("ch_express_news", "Express News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/express-news-live.webp?id=84", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/expressnews-abr/playlist.m3u8", sortOrder = 10),
        ChannelEntity("ch_aaj_news", "Aaj News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/aaj-news-live.webp?id=70", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/AajNews-abr/playlist.m3u8", sortOrder = 11),
        ChannelEntity("ch_ptv_news", "PTV News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/1750321735602.webp?id=97", fastLink = "https://cdn23lhr.tamashaweb.com:8087/jazzauth/PTVNews-abr/playlist.m3u8", sortOrder = 12),
        ChannelEntity("ch_al_jazeera", "Al Jazeera", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/1706163791-logo.webp?id=57", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/AL-Jazeera-abr/playlist.m3u8", sortOrder = 13),
        ChannelEntity("ch_dawn_news", "Dawn News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/dawn-news-live.webp?id=44", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/DawnNews-abr/playlist.m3u8", sortOrder = 14),
        ChannelEntity("ch_cnn", "CNN", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/cnn-news-live.webp?id=34", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/Livecnn-abr/playlist.m3u8", sortOrder = 15),
        ChannelEntity("ch_gnn", "GNN", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/gnn-live.webp?id=68", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/GNN-abr/playlist.m3u8", sortOrder = 16),
        ChannelEntity("ch_24_news", "24 News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/channel-24-live.webp?id=60", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/24News-abr/playlist.m3u8", sortOrder = 17),
        ChannelEntity("ch_dw_news", "DW News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/DW-english-live.webp?id=21", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/DWNews-abr/playlist.m3u8", sortOrder = 18),
        ChannelEntity("ch_hum_tv", "Hum TV", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/HUM-TV-Channel-logo.webp?id=30", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/humTV-abr/playlist.m3u8", sortOrder = 19),
        ChannelEntity("ch_ary_digital", "ARY Digital", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/ary-digital-live-logo.webp?id=51", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/ARYdigital-abr/playlist.m3u8", sortOrder = 20),
        ChannelEntity("ch_geo_ent", "Geo Ent.", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/geo-entertainment-live.webp?id=98", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/GeoEntertainment-abr/playlist.m3u8", sortOrder = 21),
        ChannelEntity("ch_green_ent", "Green Ent.", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/1702552123-logo.webp?id=17", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/Green_Entertainment-abr/playlist.m3u8", sortOrder = 22),
        ChannelEntity("ch_ary_zindagi", "ARY Zindagi", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/ary-zindagi-live-logo.webp?id=58", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/ARYzindagi-abr/playlist.m3u8", sortOrder = 23),
        ChannelEntity("ch_aaj_ent", "Aaj Ent.", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/aaj-entertainment-live.webp?id=75", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/AajEntertainment-abr/playlist.m3u8", sortOrder = 24),
        ChannelEntity("ch_see_tv", "See TV", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/see-tv-live.webp?id=71", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/seeTV-abr/playlist.m3u8", sortOrder = 25),
        ChannelEntity("ch_urdu1", "Urdu1", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/urdu-1-live.webp?id=64", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/urdu-1-abr/playlist.m3u8", sortOrder = 26),
        ChannelEntity("ch_bol_ent", "Bol Ent.", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/bol-entertainment-live.webp?id=33", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/BolEntertainment-abr/playlist.m3u8", sortOrder = 27),
        ChannelEntity("ch_express_ent", "Express Ent.", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/express-entertainment-live.webp?id=64", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/ExpressEntertainment-abr/playlist.m3u8", sortOrder = 28),
        ChannelEntity("ch_play_tv", "Play TV", "jazz_tv", "entertainment", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/play-tv-live.webp?id=18", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/play-abr/playlist.m3u8", sortOrder = 29),
        ChannelEntity("ch_sab_tv", "Sab TV", "jazz_tv", "entertainment", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/1686044497-logo.webp?id=59", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/SabTV-abr/playlist.m3u8", sortOrder = 30),
        ChannelEntity("ch_aan_tv", "AAN TV", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/1681977574-logo.webp?id=23", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/AAN-TV-abr/playlist.m3u8", sortOrder = 31),
        ChannelEntity("ch_hum_sitaray", "Hum Sitaray", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/HUM-Sitaray-Channel-logo.webp?id=27", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/HumSitaray-abr/playlist.m3u8", sortOrder = 32),
        ChannelEntity("ch_tv_one", "TV One", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/tv-one-live.webp?id=92", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/TVOne-abr/playlist.m3u8", sortOrder = 33),
        ChannelEntity("ch_a_plus", "A Plus", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/a-plus-live.webp?id=86", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/Aplus-abr/playlist.m3u8", sortOrder = 34),
        ChannelEntity("ch_madni_channel", "Madni Channel", "jazz_tv", "islamic", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/madani-channel-live.webp?id=59", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/Madni-abr/playlist.m3u8", sortOrder = 35),
        ChannelEntity("ch_8xm", "8XM", "jazz_tv", "music", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/8xm-live.webp?id=92", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/8xm-abr/playlist.m3u8", sortOrder = 36),
        ChannelEntity("ch_jalwa", "Jalwa", "jazz_tv", "music", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/jalwa-tv-live.webp?id=82", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/jalwa-abr/playlist.m3u8", sortOrder = 37),
        ChannelEntity("ch_cartoon_network", "Cartoon Network", "jazz_tv", "others", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/cartoon-network-live.webp?id=41", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/cartoonnetwork-abr/playlist.m3u8", sortOrder = 38),
        ChannelEntity("ch_baby_tv", "Baby TV", "jazz_tv", "others", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/baby-tv-live.webp?id=71", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/BabyTV-abr/playlist.m3u8", sortOrder = 39),
        ChannelEntity("ch_pashto_1", "Pashto 1", "jazz_tv", "others", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/HUM-Pashto-Channel-logo.webp?id=29", fastLink = "https://cdn12isb.tamashaweb.com:8087/YlUHeDQb7a/Pashto1-abr/playlist.m3u8", sortOrder = 40),
        ChannelEntity("ch_aur_life", "AurLife", "jazz_tv", "drama", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/1745518766547.webp?id=37", fastLink = "https://cdn05khi.tamashaweb.com:8087/jazzauth/AurLife-abr/playlist.m3u8", sortOrder = 41),
        ChannelEntity("ch_6ae6bd4826e8f", "Aik News", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/AIKNEWS-LOGO.webp?id=35", fastLink = "https://cdn21lhr.tamashaweb.com:8087/jazzauth/PNN-abr/playlist.m3u8", sortOrder = 42),
        ChannelEntity("ch_6ae6bdc03d922", "Rohi TV", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/rohi-live.webp?id=93", fastLink = "https://cdn05khi.tamashaweb.com:8087/jazzauth/RohiTV-abr/playlist.m3u8", sortOrder = 43),
        ChannelEntity("ch_6ae6bed7ab701", "Kohinoor TV", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/kohenoor-tv-live.webp?id=26", fastLink = "https://cdn21lhr.tamashaweb.com:8087/jazzauth/KohinoorTV-abr/playlist.m3u8", sortOrder = 44),
        ChannelEntity("ch_6ae6bf4d7b62f", "Channel 5", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/TMSH-1723464325328.webp?id=86", fastLink = "https://cdn23lhr.tamashaweb.com:8087/jazzauth/Channel5-abr/playlist.m3u8", sortOrder = 45),
        ChannelEntity("ch_6ae6bfc365380", "Public TV", "jazz_tv", "news", "https://canvas.tamashaweb.com/jazzlive/uploads/channels/logo/public-news-live.webp?id=40", fastLink = "https://cdn21lhr.tamashaweb.com:8087/jazzauth/PublicTV-abr/playlist.m3u8", sortOrder = 46),

        // ZONG TV CHANNELS
        ChannelEntity("z_madni", "Madni Channel", "zong_tv", "islamic", "https://images.mjunoon.tv:8181/logo/Madni-TV-mjunoon.webp", fastLink = "https://cdn5.mjunoon.tv:8087/web/Madni-121/live/121H/chunks.m3u8", sortOrder = 1),
        ChannelEntity("z_saudiquran", "Saudi Quran", "zong_tv", "islamic", "https://images.mjunoon.tv:8181/logo/Quran-Tv-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/SaudiQuran-142/live/142M/chunks.m3u8", sortOrder = 2),
        ChannelEntity("z_saudisunnah", "Saudi Sunnah", "zong_tv", "islamic", "https://images.mjunoon.tv:8181/logo/Sunnah-TV-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/SaudiSunnah-141/live/141H/chunks.m3u8", sortOrder = 3),
        ChannelEntity("z_champion", "Champion TV", "zong_tv", "sports", "https://images.mjunoon.tv:8181/logo/champion-tv-mjunoon.webp", fastLink = "https://cdn5.mjunoon.tv:8087/web/champion-177/live/177H/chunks.m3u8", sortOrder = 4),
        ChannelEntity("z_samaa", "Samaa TV", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/samaa-tv-mjunoon.webp", fastLink = "https://cdn5.mjunoon.tv:8087/web/SAMAA-173/live/173H/chunks.m3u8", sortOrder = 5),
        ChannelEntity("z_gnn", "GNN News", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/gnn.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/gnnnews-181/live/181M/chunks.m3u8", sortOrder = 6),
        ChannelEntity("z_abbtak", "Abb Takk", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/Abb-Takk-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/AbbTakNews-133/live/133H/chunks.m3u8", sortOrder = 7),
        ChannelEntity("z_neo", "Neo News", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/Neo-News-logo-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/Neo-110/live/110M/chunks.m3u8", sortOrder = 8),
        ChannelEntity("z_lhrrang", "Lahore Rang", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/Lahore-Rang-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/lhrrang-179/live/179M/chunks.m3u8", sortOrder = 9),
        ChannelEntity("z_cnn", "CNN", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/cnn-news-logo-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/cnn-86/live/86H/chunks.m3u8", sortOrder = 10),
        ChannelEntity("z_aljazeera", "Al Jazeera", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/aljazeera-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/aljazeera-148/live/148M/chunks.m3u8", sortOrder = 11),
        ChannelEntity("z_dw", "DW News", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/DW-Logo-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/DW-136-4A/live/136-4AH/chunks.m3u8", sortOrder = 12),
        ChannelEntity("z_khyber", "Khyber News", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/Khaber-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/KhyberNews-160/live/160M/chunks.m3u8", sortOrder = 13),
        ChannelEntity("z_timenews", "Time News", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/times_news-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/time-news-172/live/172M/chunks.m3u8", sortOrder = 14),
        ChannelEntity("z_ktnnews", "KTN News", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/KTN-news-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/KTNNews-151/live/151M/chunks.m3u8", sortOrder = 15),
        ChannelEntity("z_trt", "TRT World", "zong_tv", "news", "https://images.mjunoon.tv:8181/logo/TRT-World-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/TRTENG-153/live/153H/chunks.m3u8", sortOrder = 16),
        ChannelEntity("z_tvone", "TV One", "zong_tv", "drama", "https://images.mjunoon.tv:8181/logo/Tvone-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/TV1-129/live/129H/chunks.m3u8", sortOrder = 17),
        ChannelEntity("z_urdu1", "Urdu 1", "zong_tv", "drama", "https://images.mjunoon.tv:8181/logo/Urdu-1-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/Urdu1-158-4/playlist.m3u8", sortOrder = 18),
        ChannelEntity("z_apna", "Apna Channel", "zong_tv", "drama", "https://images.mjunoon.tv:8181/logo/Apna-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/ApnaChannel-134/live/134H/chunks.m3u8", sortOrder = 19),
        ChannelEntity("z_avt", "AVT Khyber", "zong_tv", "drama", "https://cimages.mjunoon.tv:10088/avt-khyber-tv-live.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/AVTKhyber-114/live/114M/chunks.m3u8", sortOrder = 20),
        ChannelEntity("z_8xm", "8XM", "zong_tv", "music", "https://images.mjunoon.tv:8181/logo/8xm-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/8XM-131/live/131H/chunks.m3u8", sortOrder = 21),
        ChannelEntity("z_jalwa", "Jalwa TV", "zong_tv", "music", "https://images.mjunoon.tv:8181/logo/Jalwa-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/JalwaTV-135/live/135M/chunks.m3u8", sortOrder = 22),
        ChannelEntity("z_movieone", "Movie One", "zong_tv", "movies", "https://images.mjunoon.tv:8181/logo/movie-one-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/movie-one-176/live/176H/chunks.m3u8", sortOrder = 23),
        ChannelEntity("z_cartoon", "Cartoon Network", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/cartoon-network-logo-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/cartoon-network-87/live/87H/chunks.m3u8", sortOrder = 24),
        ChannelEntity("z_animal", "Animal Planet", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/animal-planet-logo.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/Animal-Planet-158-3/live/158-3M/chunks.m3u8", sortOrder = 25),
        ChannelEntity("z_waseb", "Waseb", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/Waseb-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/WASEB-130/live/130M/chunks.m3u8", sortOrder = 26),
        ChannelEntity("z_kashish", "Kashish", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/Kashish-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/Kashish-150/live/150M/chunks.m3u8", sortOrder = 27),
        ChannelEntity("z_pashto", "Pashto TV", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/Pashto1-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/PASHTOTV-119/live/119M/chunks.m3u8", sortOrder = 28),
        ChannelEntity("z_afghan", "Afghan TV", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/Afghan-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/afghantv-154/live/154M/chunks.m3u8", sortOrder = 29),
        ChannelEntity("z_ktn", "KTN", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/KTN-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/KTN-149/live/149M/chunks.m3u8", sortOrder = 30),
        ChannelEntity("z_kay2", "Kay 2", "zong_tv", "others", "https://images.mjunoon.tv:8181/logo/Kay2-mjunoon.webp", fastLink = "https://vodzong.mjunoon.tv:8087/web/KAY2-127/live/127M/chunks.m3u8", sortOrder = 31)
    )
}
