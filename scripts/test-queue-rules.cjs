// Offline checks for the subset of RTDB expressions used by the queue policy.
// This does not compile Firebase rules or simulate parent access grants.
const assert = require('node:assert/strict');
const vm = require('node:vm');
const queues = require('../database.rules.json').rules.rooms._matchmaking;
const now = 1800000000000;
const code = 'ABCDE';
let checks = 0;

function snapshot(value) {
    return {
        exists: () => value != null,
        isNumber: () => typeof value === 'number',
        isString: () => typeof value === 'string',
        val: () => value ?? null,
        child: path => snapshot(String(path).split('/').reduce((o, k) => o?.[k], value))
    };
}

function evaluate(expression, context) {
    // Firebase string.matches(regex) corresponds to JavaScript regex.test(string).
    return vm.runInNewContext(expression.replace(/(newData\.val\(\)|\$roomCode)\.matches\((\/[^/]+\/)\)/g, '$2.test($1)'), context);
}

for (const suffix of ['3','5','TEAM_3','TEAM_5']) {
    const key = 'openRooms_' + suffix;
    const entry = queues[key].$roomCode;
    const pointer = queues['openRoomCode_' + suffix];
    const stamp = now - 5000;
    const room = {hostUid:'host', members:{host:true, fourth:true}, status:'WAITING',
        totalRounds:Number(suffix.slice(-1)), isPublicMatchmaking:true,
        createdAtMs:stamp, expiresAtMs:now + 600000,
        quickMode:suffix.startsWith('TEAM') ? 'TEAM' : null};

    function check(expected, rule, uid, before, after, current=room, indexed=false, roomCode=code) {
        const rooms = {[code]:current, _matchmaking:{[key]:indexed ? {[code]:stamp} : {}}};
        const context = {now, auth:uid ? {uid} : null, root:snapshot({rooms}),
            data:snapshot(before), newData:snapshot(after), $roomCode:roomCode};
        const allowed = evaluate(rule['.write'], context) &&
            (after == null || evaluate(rule['.validate'], context));
        assert.equal(allowed, expected, JSON.stringify({key,uid,before,after,current,indexed}));
        checks++;
    }

    check(true,entry,'host',null,stamp);
    check(false,entry,'host',null,stamp+1);
    check(false,entry,'host',null,stamp,room,false,'bad');
    check(true,pointer,'host',null,code);
    check(false,pointer,'host','OTHER',code);
    check(false,pointer,'other',null,code);
    check(true,pointer,'other',null,code,room,true);
    check(false,pointer,'other',null,'INVALID!',room,true);
    for (const [rule,value] of [[entry,stamp],[pointer,code]]) {
        check(false,rule,null,null,value);
        check(false,rule,null,value,null);
        check(false,rule,'other',null,value);
        check(false,rule,'other',value,null);
        check(true,rule,'fourth',value,null);
        check(true,rule,'other',value,value);
        check(true,rule,'other',null,null);
        check(true,rule,'other',value,null,null);
        check(false,rule,'host',null,value,null);
        for (const delta of [{status:'IN_GAME'},{status:'FINISHED'},{isPublicMatchmaking:false},
            {totalRounds:room.totalRounds===3?5:3},{quickMode:room.quickMode?null:'TEAM'},
            {expiresAtMs:now-1},{createdAtMs:now-300001},{createdAtMs:now+60001}]) {
            const invalid = {...room,...delta};
            check(false,rule,'host',null,value,invalid);
            check(true,rule,'other',value,null,invalid);
        }
    }
}
console.log(checks + ' offline queue checks passed');
