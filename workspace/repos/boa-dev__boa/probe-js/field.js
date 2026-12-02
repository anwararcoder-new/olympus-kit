function plus1(v, ctx) { return (init) => init + 1; }
class F { @plus1 x = 1; }
console.log(new F().x);
