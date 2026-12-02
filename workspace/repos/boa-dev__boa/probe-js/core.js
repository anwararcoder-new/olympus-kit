const log = [];
function trace(v, ctx) { log.push(ctx.kind + ":" + String(ctx.name) + ":" + ctx.static); return function (...a) { return "T(" + v.apply(this, a) + ")"; }; }
function twice(v, ctx) { return function (...a) { return v.apply(this, a) + v.apply(this, a); }; }
function upper(v, ctx) { return function () { return String(v.call(this)).toUpperCase(); }; }
function tag(cls, ctx) { log.push("class:" + ctx.name); return class extends cls { tagged() { return true; } }; }
@tag
class C {
  @trace @twice m(x) { return x; }
  @upper get g() { return "abc"; }
  @trace static s() { return 7; }
}
const c = new C();
console.log(JSON.stringify([c.m(2), c.g, C.s(), c.tagged(), log]));
