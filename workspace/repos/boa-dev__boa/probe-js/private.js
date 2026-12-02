function exposeGet(v, ctx) { globalThis.getP = ctx.access.get; }
class P { @exposeGet #m() { return 42; } }
console.log(getP(new P())());
