function dbl(v, ctx) { return { get() { return v.get.call(this) * 2; }, set(n) { v.set.call(this, n); } }; }
class Q { @dbl accessor n = 3; }
const q = new Q(); q.n = 5; console.log(q.n);
