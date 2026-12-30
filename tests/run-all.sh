#!/usr/bin/env bash
# Runs every Marshintine test suite against this checkout (used by CI; works on Linux, macOS and FreeBSD).
#   tests/run-all.sh            build with Gradle, then run all suites
#   SUITES="V0118RegionLightingAndVerticalityTest XlaTest" tests/run-all.sh   only some
# Each suite is a plain Java program that prints PASS/FAIL lines and ends with "ALL ... PASSED".
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"; cd "$ROOT"
if [ -x ./gradlew ]; then G=./gradlew; else G=gradle; fi
"$G" --no-daemon -q stageGame || exit 1
"$G" --no-daemon -q -p MarshLauncher classes stageLauncher || exit 1
GLIB="$ROOT/build/package/game/lib"
# a few suites compile the game themselves and look for the LWJGL jars in libs/
for j in "$GLIB"/lwjgl*.jar; do [ -f "libs/$(basename "$j")" ] || cp "$j" libs/; done
CP="$ROOT/build/tests:$GLIB/*:$ROOT/libs/*:$ROOT/MarshLauncher/build/classes/java/main:$ROOT/MarshLauncher/build/package/launcher/*:$ROOT/src/main/resources"
mkdir -p build/tests
javac -nowarn -encoding UTF-8 -d build/tests -cp "$CP" tests/*.java 2>&1 | grep -v "^Note:" || true
ALL="Test5 P15Test FluidTest MobTest XlaTest WorldgenTest RenderTest V013Test V014Test V015Test V015BTest V015CTest V015DTest V016Test V017Test V018Test V019Test V0110Test V0111Test V0112Test BaaTest VisualPolishTest V0113Test V0114TextureAndWorldgenTest V0115AbandonedVillageTest V0116MusicAndAudioTest LauncherOverhaulTest V0117InfiniteIdsAndParticlesTest V0118RegionLightingAndVerticalityTest V0119StratosphereAndWeatherTest V0120CompendiumAndPresetsTest V0121ToolsAndLightTest V0122KeepsAndVoidGateTest V0123HollowAwakensTest V0124HollowRuinsAndGearTest V0125VoidNetAndDerelictsTest V0126AirshipsTest V0127ControlsTest V0128AudioTest V0129HollowDepthsTest V0130CaveBiomesTest V0131AuditTest V0132SaveAuditTest V0133ServerTest V0134ServerRulesTest V0135ServerAuditTest V0136HollowCathedralTest V0137CathedralAtmosphereTest V0138VesperWraithTest V0139LoreBooksTest V0140StacksAndDropsTest V0141HollowBridgesTest V0142HollowBiospheresTest V0143OreOrbsTest V0144BiosphereLifeTest V0145BiospheresWorldTest V0146GreatGateTest V0147OptimisationTest V0148DrownedCapitalTest V0149HollowSpeedTest V0150CapitalLootTest V0151DrownedRegentTest V0152HollowMusicTest V0153VoidStrandsTest V0154ThornsTest V0155TallChunkSpeedTest V0156OverhangsTest V0157HighlandBiomesTest V0158CaveUpgradeTest V0159CaveBiomesTest V0160LavaAndRavinesTest V0161ShatteredEchoTest V0162NeroStoneTest V0163KeptGardensTest V0164LevelWaterTest V0165TitleScreenTest V0166FixesTest V0167MonstersTest V0168LowlandsTest V0169WorldStartTest V0170SpectatorTest V0171FarmTest V0172DeltaTest V0173LopanTest V0174BadlandsTest V0175ShrinesTest V0176EmberForgeTest V0177HollowBelowTest V0178AuditTest V0179VoidRiftsTest V0180RiftcraftTest V0181RiftWardenTest V0182AbyssTest V0183GloomraysTest V0184ClimbersRestTest V0185RootsTest V0186LanternMothsTest V0187RootwoodTest V0188RootmotherTest V0189TwoHeartsTest V0190ClosingAuditTest V0191ToolWearTest V0192AnvilAndBookTest V0193PlayerInInventoryTest V0194SkyOpensTest V0195GuideAndWolvesTest V0196StarfallTest V0197AstralForgeTest V0198TemplesOfEonTest V0199SkyCreaturesTest V01100SkyDomesTest V01101BattleTowersTest V01102AercloudsTest V01103CrokelinsTest V01104FluxPlainsTest V01105SkyCryptsTest V01106ShatteredTowerTest V01107SkyRelicsTest V01108SkyForgeTest V01109SkyGardensTest V01110EloyionTest V01111YemoraTest V01112BaublesTest V01113GrandGatewayTest V01114SkysongTest V01115TheFiveTest V01116SeasOpenTest V01117FishingBaublesTest V01118BugHuntTest V01119BugHuntTest V01120BugHuntTest V01121BugHuntTest V01122BugHuntTest V01123BugHuntTest V01124BugHuntTest V01125BugHuntTest V01126UnderTheHillTest V01127HollowBreathesTest V01128MistAndSilverTest V01129HighlandNightsTest V01130LivingLandTest V01131ClarsachTest V01132SoundPolishTest V01133SoundscapesCodaTest V01134AuditTest V01135NexusRingTest V01136UndercityTest V01137CityWakesTest V01138CrossingTest V01139GrandNexusTest V01140RingLoreTest V01141ElderTomesTest V01142ShelvesTest V01143WritersDeskTest V01144ScrollsTest V01145EnchantedScrollsTest V01146WaystationsTest V01147ParticlesTest V01148BratLightTest V01149TorchesTest V01150BeesTest V01151LampsTest V01152LeatherCursesTest V01153MouseTweaksTest V01153LeatherArtTest V01153BannersTest V01154TrimsTest V01155SkiesTest V01156ArmourArtTest V01157FarHorizonsTest V01158FarLandTest V01159FarDetailTest V01160MasonryTest V01161InkTest V01162HammerTest V01163ShadeTest V01164StairsKilnTest V01165ChestsTest V01166TiersTest V01167ServerTest V01168RulesPacksTest V01169SingleLifeTest V01170FlatteningTest V01171GlassworksTest V01172GlassworksTwoTest V01173UnstatingTest V01174RealmLayoutTest V01175TallerWorldTest V01176StreamingChunksTest V01177SmokeworksTest V01178HighlandWoodsTest V01179WorldOfColourTest V01180PotteryTest V01181BottlesTest V01182DryingRackTest V01183LoomTartanTest V01184ControllerTest V01185LarderTest V01186CavesTest V01187LakesTest V01188CozyTest V01189CrittersTest V01190CozySoundTest V01191HomeTest V01192BraesTest V01193FastLaneTest V01194NamedWaresTest V01195LanternsTest V01196FieldNotesTest V01197CommandCoresTest V01198SkinWorkshopTest V01199ArtPackTest V01200FeatsTest V01201LeadsTest V01202GarronsTest V01203AnimalsTest V01204RopesTest V01205FixesTest V01206PolishTest V01207HdArtTest V01208FlickerTest V01209GlassTest V01210GoatsTest V01211ChampionsTest V01212CuteGoatsTest V01213MetalworkTest V01214SoftSoundsTest V01215TwoFactorTest V01216CarpentryTest V01218StagingTest V01219MindsTest V01220WildMindsTest V01221FoxesTest V01222IndustryTest V01223IndustryIITest V01224BoreRigTest V01225BeltsTest V01226FanTest V01227DelvingTest V01228GrinderTest V01229PowerTest V01230BellowsTest V01231PressTest V01232VatTest V01233WinchTest V01234TurntableTest V01235PlatformTest MaintenanceTest GateAudit XrayTest"
FAILED=""
for t in ${SUITES:-$ALL}; do
  out="$(java -Djava.awt.headless="${HEADLESS:-false}" -Dmarsh.game="$ROOT" -cp "$CP" "xyz.etworks.marshintine.$t" 2>&1)"; code=$?
  last="$(echo "$out" | grep -E '^FAIL|PASSED|FAILED|missing even' | tail -3 | tr '\n' ' ')"
  echo "== $t: ${last:-exit $code}"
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
if [ -n "$FAILED" ]; then echo "FAILED SUITES:$FAILED"; exit 1; fi
echo "ALL SUITES PASSED"
