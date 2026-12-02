const order = [];
function d(v, ctx) { ctx.addInitializer(function () { order.push("init:" + ctx.name); }); }
class A { @d m() {} x = order.push("field"); }
new A();
console.log(JSON.stringify(order));
