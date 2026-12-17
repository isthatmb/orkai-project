-- gymclass-mod.lua
-- GameGuardian script for Gym Class VR
-- Place in /sdcard/GameGuardian/scripts/ and run from GG overlay
-- or:  adb push gymclass-mod.lua /sdcard/GameGuardian/scripts/

local MODS = {
    autoShoot   = false,
    infiniteReps = false,
    slowMo      = false,
    megaBall    = false,
}

-- ── Helpers ─────────────────────────────────────────────

local function getUnityAddress()
    -- Find the libunity address for memory scanning
    local lib = gg.getRangesList("libunity.so")
    if lib and #lib > 0 then
        return lib[1].start
    end
    return nil
end

local function setTimeScale(value)
    -- UnityEngine.Time::set_timeScale
    -- Search for a float value we can write to
    local results = gg.searchNumber("1.0", gg.TYPE_FLOAT)
    for _, r in pairs(results or {}) do
        -- Heuristic: timeScale is usually near other time values
        -- Write all candidates matching 1.0 that are in the time domain
        gg.setValue(r.address, value)
    end
end

local function setBallScale()
    -- Scale Vector3 on the basketball to 3.0
    local results = gg.searchNumber("1.0;1.0;1.0", gg.TYPE_FLOAT)
    for _, r in pairs(results or {}) do
        gg.setValue(r.address,     3.0)
        gg.setValue(r.address + 4, 3.0)
        gg.setValue(r.address + 8, 3.0)
    end
end

local function resetBallScale()
    local results = gg.searchNumber("3.0;3.0;3.0", gg.TYPE_FLOAT)
    for _, r in pairs(results or {}) do
        gg.setValue(r.address,     1.0)
        gg.setValue(r.address + 4, 1.0)
        gg.setValue(r.address + 8, 1.0)
    end
end

local function setInfiniteReps()
    -- Search for rep count (small int) and lock it high
    local results = gg.searchNumber("15", gg.TYPE_DWORD)
    for _, r in pairs(results or {}) do
        gg.setValue(r.address, 9999)
    end
end

-- ── Menu ────────────────────────────────────────────────

function buildMenu()
    local items = {}
    local labels = {
        [1] = {"🎯 Auto-Shoot",    MODS.autoShoot},
        [2] = {"♾️ Infinite Reps", MODS.infiniteReps},
        [3] = {"🐌 Slow Motion",   MODS.slowMo},
        [4] = {"🏈 Mega Ball",     MODS.megaBall},
    }

    local menuText = "⚡ GymClass Mod Menu ⚡\n\n"
    for i, info in pairs(labels) do
        local state = info[2] and "✅ ON" or "❌ OFF"
        menuText = menuText .. i .. ". " .. info[1] .. "  [" .. state .. "]\n"
    end
    menuText = menuText .. "\n5. Apply All\n0. Exit"

    gg.alert(menuText, "Toggle")
    local choice = tonumber(gg.getResult and gg.getResult() or gg.choice({
        "🎯 Auto-Shoot",
        "♾️ Infinite Reps",
        "🐌 Slow Motion",
        "🏈 Mega Ball",
        "Apply All",
    }))

    if choice == 1 then
        MODS.autoShoot = not MODS.autoShoot
    elseif choice == 2 then
        MODS.infiniteReps = not MODS.infiniteReps
    elseif choice == 3 then
        MODS.slowMo = not MODS.slowMo
    elseif choice == 4 then
        MODS.megaBall = not MODS.megaBall
    elseif choice == 5 then
        MODS.autoShoot    = true
        MODS.infiniteReps = true
        MODS.slowMo       = true
        MODS.megaBall     = true
    else
        return false
    end

    return true
end

-- ── Main loop ───────────────────────────────────────────

gg.setVisible(true)

while true do
    if not buildMenu() then
        break
    end

    -- Apply active mods
    if MODS.slowMo then
        setTimeScale(0.3)
    else
        setTimeScale(1.0)
    end

    if MODS.megaBall then
        setBallScale()
    else
        resetBallScale()
    end

    if MODS.infiniteReps then
        setInfiniteReps()
    end

    if MODS.autoShoot then
        -- Auto-shoot: find ball Rigidbody and set upward velocity
        local ballRB = gg.searchNumber("0;0;0", gg.TYPE_FLOAT)
        for _, r in pairs(ballRB or {}) do
            gg.setValue(r.address + 4, 8.0)  -- Y velocity = 8
        end
    end

    gg.sleep(200)
end

gg.toast("GymClass Mod done!")