# Huawei's Ads Kit finds parts of itself by name: keep them, as Huawei asks
-keep class com.huawei.openalliance.ad.** { *; }
-keep class com.huawei.hms.ads.** { *; }

# Huawei's IAP can use its analytics and its payment pages for phones without HMS Core. Neither is in this build: the
# library looks for them by name before using them, so their absence is fine
-dontwarn com.huawei.hianalytics.**
-dontwarn com.huawei.hms.iapfull.**
