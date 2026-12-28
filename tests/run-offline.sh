#!/usr/bin/env bash
# Builds and tests Marshintine with only a JDK 21 (no Gradle, no network): compiles the game against libs/*.jar
# (put the LWJGL jars there first: git fetch origin dev-libs && git checkout origin/dev-libs -- libs/), compiles
# MarshLauncher, then runs every suite (or SUITES="..."). Used by the daily maintenance runs.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; cd "$ROOT"
ls libs/lwjgl-3*.jar >/dev/null 2>&1 || { echo "libs/lwjgl-*.jar missing: git fetch origin dev-libs && git checkout origin/dev-libs -- libs/"; exit 2; }
B="$ROOT/build/offline"; rm -rf "$B"; mkdir -p "$B/game" "$B/launcher" "$B/tests"
javac -nowarn -Xlint:none -encoding UTF-8 -proc:none -d "$B/game" -cp "libs/*" $(find src/main/java -name '*.java') || exit 1
javac --release 21 -nowarn -encoding UTF-8 -d "$B/launcher" $(find MarshLauncher/src/main/java -name '*.java') || exit 1
CP="$B/tests:$B/game:$ROOT/libs/*:$B/launcher:$ROOT/src/main/resources"
javac -nowarn -encoding UTF-8 -d "$B/tests" -cp "$CP" tests/*.java 2>&1 | grep -v "^Note:\|warning\|Unsafe\|^ *^" || true
java -cp "$B/game:libs/*:src/main/resources" xyz.etworks.marshintine.RbisValidator . | tail -1
ALL="Test5 P15Test FluidTest MobTest XlaTest WorldgenTest RenderTest V013Test V014Test V015Test V015BTest V015CTest V015DTest V016Test V017Test V018Test V019Test V0110Test V0111Test V0112Test BaaTest VisualPolishTest V0113Test V0114TextureAndWorldgenTest V0115AbandonedVillageTest V0116MusicAndAudioTest LauncherOverhaulTest V0117InfiniteIdsAndParticlesTest V0118RegionLightingAndVerticalityTest V0119StratosphereAndWeatherTest V0120CompendiumAndPresetsTest V0121ToolsAndLightTest V0122KeepsAndVoidGateTest V0123HollowAwakensTest V0124HollowRuinsAndGearTest V0125VoidNetAndDerelictsTest V0126AirshipsTest V0127ControlsTest V0128AudioTest V0129HollowDepthsTest V0130CaveBiomesTest V0131AuditTest V0132SaveAuditTest V0133ServerTest V0134ServerRulesTest V0135ServerAuditTest V0136HollowCathedralTest V0137CathedralAtmosphereTest V0138VesperWraithTest V0139LoreBooksTest V0140StacksAndDropsTest V0141HollowBridgesTest V0142HollowBiospheresTest V0143OreOrbsTest V0144BiosphereLifeTest V0145BiospheresWorldTest V0146GreatGateTest V0147OptimisationTest V0148DrownedCapitalTest V0149HollowSpeedTest V0150CapitalLootTest V0151DrownedRegentTest V0152HollowMusicTest V0153VoidStrandsTest V0154ThornsTest V0155TallChunkSpeedTest V0156OverhangsTest V0157HighlandBiomesTest V0158CaveUpgradeTest V0159CaveBiomesTest V0160LavaAndRavinesTest V0161ShatteredEchoTest V0162NeroStoneTest V0163KeptGardensTest V0164LevelWaterTest V0165TitleScreenTest V0166FixesTest V0167MonstersTest V0168LowlandsTest V0169WorldStartTest V0170SpectatorTest V0171FarmTest V0172DeltaTest V0173LopanTest V0174BadlandsTest V0175ShrinesTest V0176EmberForgeTest V0177HollowBelowTest V0178AuditTest V0179VoidRiftsTest V0180RiftcraftTest V0181RiftWardenTest V0182AbyssTest V0183GloomraysTest V0184ClimbersRestTest V0185RootsTest V0186LanternMothsTest V0187RootwoodTest V0188RootmotherTest V0189TwoHeartsTest V0190ClosingAuditTest V0191ToolWearTest V0192AnvilAndBookTest V0193PlayerInInventoryTest V0194SkyOpensTest V0195GuideAndWolvesTest V0196StarfallTest V0197AstralForgeTest V0198TemplesOfEonTest V0199SkyCreaturesTest V01100SkyDomesTest V01101BattleTowersTest V01102AercloudsTest V01103CrokelinsTest V01104FluxPlainsTest V01105SkyCryptsTest V01106ShatteredTowerTest V01107SkyRelicsTest V01108SkyForgeTest V01109SkyGardensTest V01110EloyionTest V01111YemoraTest V01112BaublesTest V01113GrandGatewayTest V01114SkysongTest V01115TheFiveTest V01116SeasOpenTest V01117FishingBaublesTest V01118BugHuntTest V01119BugHuntTest V01120BugHuntTest V01121BugHuntTest V01122BugHuntTest V01123BugHuntTest V01124BugHuntTest V01125BugHuntTest V01126UnderTheHillTest V01127HollowBreathesTest V01128MistAndSilverTest V01129HighlandNightsTest V01130LivingLandTest V01131ClarsachTest V01132SoundPolishTest V01133SoundscapesCodaTest V01134AuditTest V01135NexusRingTest V01136UndercityTest V01137CityWakesTest V01138CrossingTest V01139GrandNexusTest V01140RingLoreTest V01141ElderTomesTest V01142ShelvesTest V01143WritersDeskTest V01144ScrollsTest V01145EnchantedScrollsTest V01146WaystationsTest V01147ParticlesTest V01148BratLightTest V01149TorchesTest V01150BeesTest V01151LampsTest V01152LeatherCursesTest V01153MouseTweaksTest V01153LeatherArtTest V01153BannersTest V01154TrimsTest V01155SkiesTest V01156ArmourArtTest V01157FarHorizonsTest V01158FarLandTest V01159FarDetailTest V01160MasonryTest V01161InkTest V01162HammerTest V01163ShadeTest V01164StairsKilnTest V01165ChestsTest V01166TiersTest V01167ServerTest V01168RulesPacksTest V01169SingleLifeTest V01170FlatteningTest V01171GlassworksTest V01172GlassworksTwoTest V01173UnstatingTest V01174RealmLayoutTest V01175TallerWorldTest V01176StreamingChunksTest V01177SmokeworksTest V01178HighlandWoodsTest V01179WorldOfColourTest V01180PotteryTest V01181BottlesTest V01182DryingRackTest V01183LoomTartanTest V01184ControllerTest V01185LarderTest V01186CavesTest MaintenanceTest GateAudit XrayTest"
FAILED=""
for t in ${SUITES:-$ALL}; do
  out="$(timeout 900 java -Djava.awt.headless="${HEADLESS:-false}" -Dmarsh.game="$ROOT" -cp "$CP" "xyz.etworks.marshintine.$t" 2>&1)"; code=$?
  echo "== $t: $(echo "$out" | grep -E '^FAIL|PASSED|FAILED|missing even' | tail -3 | tr '\n' ' ')"
  if [ $code -ne 0 ] || echo "$out" | grep -q '^FAIL'; then
    FAILED="$FAILED $t"
    echo "$out" | grep '^FAIL' | head -20
    [ $code -ne 0 ] && ! echo "$out" | grep -q '^FAIL' && echo "$out" | tail -15
    if [ -n "${GITHUB_ACTIONS:-}" ]; then   # show the reason as an annotation on the run page
      msg="$( (echo "$out" | grep '^FAIL' | head -8; [ $code -ne 0 ] && echo "$out" | grep -E 'Exception|Error' | head -4) | tr '\n' '|' | sed 's/%/%25/g' | cut -c1-900)"
      echo "::error title=$t failed::${msg:-exit code $code}"
    fi
  fi
done
[ -n "$FAILED" ] && { echo "FAILED SUITES:$FAILED"; exit 1; }
echo "ALL SUITES PASSED"
