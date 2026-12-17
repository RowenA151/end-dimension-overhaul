// How each creature's clips chain together in game, grouped by the state that plays them (book animation viewer).
// Each entry: [state name, what drives it, [clips in the order they play]]. A clip left out of every state lands in "Other".
// Hand-kept from the entities' basePose()/triggerAnim code: update it when a creature gains or renames a clip.
window.MOBSTATES = {
'breath-grazer': [
  ['Idle', 'Still: the main idle, with a variation now and then', ['idle','idle_stretch','idle','idle_preen','idle','idle_loll','idle_peek']],
  ['Resting', 'On a lead or settled in a herd', ['rest_drift','hover_bob','exhale']],
  ['Flying', 'Drift, bank through turns, speed up to a cruise', ['drift','turn_left','drift','turn_right','cruise','rise']],
  ['Feeding', 'Swoops down, grazes a cloud, climbs out', ['swoop','graze','feed','rise']],
  ['Startled', 'A threat near: startle, then flee', ['startled','flee']],
  ['Orbs popped', 'Each breath sac pops with a whole-body flinch', ['pop_left','orb_flinch','pop_right','orb_flinch','pop_top']],
  ['Breeding', '', ['breed']],
  ['Hurt and death', '', ['hurt','death']]],
'chorus-moth': [
  ['Flying', 'Flutters between chorus flowers and End Rods', ['fly']],
  ['Resting', 'Settled on a flower or a rod, wings opening and closing', ['rest']]],
'chorus-crawler': [
  ['Idle', 'Still: main idle and its variations', ['idle','idle_scan','idle','idle_tap','idle','idle_settle','groom']],
  ['Moving', 'Walks, turns, scurries when fast, climbs stalks', ['walk','turn_left','walk','turn_right','scurry','climb','hop']],
  ['Working the grove', 'Chews chorus, weaves, tends the hive', ['chew','weave','tend','enter_hive']],
  ['Hatching', '', ['hatch','idle']],
  ['Hurt and death', '', ['hurt','death']]],
'cluster-dragon': [
  ['Soaring', 'Holding pattern over the Eyrie', ['soar','fly_lazy','glide','fly']],
  ['Flying', 'Strafing runs and banking', ['fly','bank_left','fly','bank_right','fly_loose','glide']],
  ['Attacking', 'Wind-up, charge, strafe and spit', ['hover','charge_windup','charge','strafe','spit','hover']],
  ['Perched', 'Lands, sits on the perch, breathes and roars, takes off', ['land','perch_idle','perch_look','perch_breathe','breath','perch_wing_stretch','perch_tail_sweep','roar','perch_roar','takeoff']],
  ['Resting', 'Lies down between fights', ['lie_down','rest_curled','wake_up']],
  ['Crystals', 'Heals from and replants its crystals, sheds scales', ['crystal_heal','replant','shed_scale']],
  ['Hurt, death, rebirth', '', ['hurt','death','resummon']]],
'end-brewer': [
  ['Idle', 'Main idle and its variations', ['idle','idle_look','idle','idle_stir','idle','idle_bubble','idle_shake','idle_settle']],
  ['Walking', '', ['walk','flee']],
  ['Brewing', 'Fed a clump, brews, then the brew is ready to take', ['feed','brewing','ready','take_clump','demonstrate']],
  ['Hurt and death', '', ['hurt','death']]],
'hollow': [
  ['Drifting', 'Main drift and its variations', ['drift','drift_reach','drift','drift_look','drift','drift_curl','drift_remember','drift_turn']],
  ['Loosening', 'Drifts looser as it fades', ['drift_loose','fade_away']],
  ['Restored', 'Steadies, then restores', ['steady','restore']],
  ['Hurt and death', '', ['hurt','death']]],
'ingestor': [
  ['Idle', 'Main idle and its variations', ['idle','idle_look','idle','idle_swirl','idle','idle_gulp','idle_stamp','idle_yawn']],
  ['Walking', '', ['walk']],
  ['Cultivating', 'Feeds, cultivates, gives and pours', ['feed','cultivate','give','pour']],
  ['Hurt and death', '', ['hurt','death']]],
'lith': [
  ['Drifting', 'Breathes and drifts, with variations', ['breathe','drift','drift_roll','drift','drift_stir','drift_tendrils']],
  ['Docking', 'Docks to an island, then lets go', ['dock','undock']],
  ['Wounded', '', ['hurt','limp','crumble']]],
'peeled': [
  ['Idle', 'Main idle and its variations', ['idle','idle_pick','idle','idle_twitch','idle','idle_look','idle_scratch','idle_stumble','idle_remember']],
  ['Moving', 'Walks, runs, or is led', ['walk','run','led']],
  ['Glimpse', 'Stretches into view, steps in', ['stretch_glimpse','step_in']],
  ['Provoked', 'Turns on you and attacks', ['provoked','attack']],
  ['Hurt and death', '', ['hurt','death']]],
'puffwisp': [
  ['Idle', 'Main idle and its variations', ['idle','idle_pulse','idle','idle_curl','idle','idle_twirl','idle_stretch','idle_sink']],
  ['Drifting', '', ['drift','pulse']],
  ['Tethered', 'Held on a rod or lead', ['tethered']],
  ['Breeding', '', ['breed']],
  ['Hurt and pop', '', ['hurt','pop']]],
'scutter': [
  ['Idle', 'Still, then noses the dust', ['idle','forage','idle']],
  ['Moving', 'Wanders in its group, runs from players and the First', ['walk']],
  ['Curled', 'Hurt: rolls into a ball for four seconds', ['curl']]],
'seam-crawler': [
  ['Idle', 'Main idle and its variations', ['idle','idle_groom','idle','idle_taste','idle','idle_twitch']],
  ['Moving', 'Walks, turns, climbs seams', ['walk','turn_left','walk','turn_right','climb']],
  ['Hunting', 'Freezes when seen, stalks, leaps, bites and spins', ['freeze','stalk','leap','attack','spin']],
  ['Hurt and death', '', ['hurt','death']]],
'shardmole': [
  ['Idle', '', ['idle']],
  ['Moving', '', ['walk']],
  ['Dug in', 'A player or a First too close: it digs in until only its crystals show', ['burrow']]],
'shellless-shulker': [
  ['Idle', 'Main idle and its variations', ['idle','idle_look','idle','idle_curl','idle','idle_shiver']],
  ['Emerging', '', ['emerge','idle']],
  ['Moving', 'Walks, runs, clings to walls', ['walk','run','cling']],
  ['Attacking', '', ['leap','bite']],
  ['Hurt and death', '', ['hurt','death']]],
'tear-cube': [
  ['Idle', 'Main idle and its variations', ['idle','idle_wobble','idle','idle_swirl','idle','idle_settle']],
  ['Hopping', 'Crouch, hop, fall, land', ['crouch','hop','fall','land']],
  ['Hurt and death', '', ['hurt','death']]],
'tear-frog': [
  ['Idle', 'Main idle and its variations', ['idle','idle_look','idle','idle_shift','idle','idle_settle','look','sac_puff','croak']],
  ['Moving', 'Walks, leaps, hops fast, lands', ['walk','leap','land','hop_fast','land']],
  ['Swimming', '', ['swim']],
  ['Feeding', 'Tongue out, eats', ['tongue','eat']],
  ['Hurt and death', '', ['hurt','death']]],
'the-first': [
  ['Idle', 'Main idle and its variations', ['idle','idle_halo','idle','idle_sway','idle','idle_hands','idle_shift','idle_glance','idle_reach']],
  ['Role idles', 'Each role adds two idles of its own', ['idle_wellkeeper_vessel','idle_wellkeeper_watch','idle_mender_brace','idle_mender_lens','idle_gatherer_basket','idle_gatherer_forage','idle_wayfinder_lantern','idle_wayfinder_point','idle_mourner_vigil','idle_mourner_grieve','idle_elder_tendrils','idle_elder_rest']],
  ['Walking', 'Its stretched walk (the Elder has its own)', ['stretch_walk','stretch_walk_elder','stalk']],
  ['Near a player', 'Listens, considers, offers', ['listen','consider','offering']],
  ['Mourning', '', ['mourn']],
  ['Phasing', 'Flickers, phases out and back in', ['flicker','phase_out','phase_in']],
  ['Converting', '', ['convert']],
  ['Hurt, attack, death', '', ['attack','hurt','death']]],
'threshold-keeper': [
  ['Idle', 'Main idle and its variations', ['idle','idle_scan','idle','idle_chains','idle','idle_shift','idle_guard','idle_keystone','idle_vigil']],
  ['Dormant', 'Waits in its chamber, then emerges', ['dormant','emerge']],
  ['Moving', 'Walks, strides, stalks, runs', ['walk','stride','stalk','run']],
  ['Fighting', 'Takes its stance, glares, pulls chains, sweeps and slams', ['combat_stance','glare','chain_pull','sweep','slam','phase_shift']],
  ['Opened', 'Its weak point shows', ['vulnerable']],
  ['Hurt and death', '', ['hurt','death']]],
'vaulter': [
  ['Idle', 'Main idle and its variations', ['idle','idle_rear','idle','idle_stretch','idle','idle_roll','sit']],
  ['Moving', 'Walk, gallop, charge', ['walk','gallop','charge']],
  ['Vaulting', 'Leaps, glides, lands', ['leap','glide','land']],
  ['Feeding', 'Eats or refuses', ['eat','refuse']],
  ['Hurt and death', '', ['hurt','death']]],
'void-drifter': [
  ['Drifting', 'Main drift and its variations', ['drift','drift_roll','drift','drift_yawn','drift','drift_filaments','drift_dip']],
  ['Ridden', 'Under a rider: turns and boosts', ['ridden','turn_left','ridden','turn_right','boost']],
  ['Swimming and leaping', 'Swims, leaps out, falls back, splashes', ['swim','leap','leap_fall','splash']],
  ['Stranded', '', ['stranded']],
  ['Breeding', '', ['love']],
  ['Hurt and death', '', ['hurt','death']]],
'void-mote': [
  ['Drifting', 'Main drift and its variations', ['drift','drift_pulse','drift','drift_flutter','drift','drift_gyre','drift_peer','drift_play']],
  ['Following', '', ['follow']],
  ['Startled', '', ['startle','fade']],
  ['Bottled', 'Caught, then let go', ['bottled','released']]],
'wyrm': [
  ['Hovering', 'Main hover and its variations', ['hover','look_around','hover','stretch','hover','preen','tail_flick','scratch','shake']],
  ['Moving', 'Drifts, swims, bursts ahead, swoops', ['drift','swim','burst','swoop']],
  ['Curled', 'Curls up to rest, coils, wakes', ['curl','coil','wake']],
  ['Angry', 'Hunts and bites', ['anger','hunt','bite']],
  ['Shedding', '', ['shed']],
  ['Hurt, fall, death', '', ['hurt','fall','death']]],
'wyrm-shadow': [
  ['Gliding', 'Main glide and its variations', ['glide','glide_ripple','glide','glide_roll','glide','glide_snap','glide_soar']],
  ['Circling', '', ['circle_left','circle_right','climb']],
  ['Attacking', 'Swoops, bites, recoils', ['swoop','bite','recoil']],
  ['Spawning', '', ['spawn']],
  ['Hurt and death', '', ['hurt','death']]]
};
