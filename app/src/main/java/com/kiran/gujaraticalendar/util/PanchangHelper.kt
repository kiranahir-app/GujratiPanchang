fun getCurrentChoghadiya(
        now: java.time.LocalDateTime = java.time.LocalDateTime.now(),
        lat: Double = DEFAULT_LAT,
        lon: Double = DEFAULT_LON
    ): Pair<ChoghadiyaSlot, String> {
        val today = now.toLocalDate()
        val sunriseToday = (calculateSunEventUt(today, lat, lon, isSunrise = true) + IST_OFFSET_HOURS + 24.0) % 24.0
        val nowHours = now.hour + (now.minute / 60.0) + (now.second / 3600.0)

        // Before today's sunrise belongs to yesterday's Night Choghadiya
        val effectiveDate = if (nowHours < sunriseToday) today.minusDays(1) else today
        val data = getGujaratiDate(effectiveDate, lat, lon)

        val formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
        for (slot in data.choghadiyaList) {
            val parts = slot.timeRange.split(" - ")
            if (parts.size == 2) {
                val startTime = LocalTime.parse(parts[0].trim(), formatter)
                val endTime = LocalTime.parse(parts[1].trim(), formatter)
                val currentTime = now.toLocalTime()

                val isInside = if (endTime.isAfter(startTime) || endTime == startTime) {
                    !currentTime.isBefore(startTime) && currentTime.isBefore(endTime)
                } else {
                    // Slot crosses midnight (e.g., 11:45 PM - 01:15 AM)
                    !currentTime.isBefore(startTime) || currentTime.isBefore(endTime)
                }

                if (isInside) {
                    return slot to parts[1].trim()
                }
            }
        }

        val fallback = data.choghadiyaList.first()
        return fallback to fallback.timeRange.substringAfter(" - ").trim()
    }
