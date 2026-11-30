# المسائل اللي اتقبلت بعد تحديث 17/11/2026

3 مسائل، كلها على ferret (debugger)، وكلها اتقبلت بالـ flow الجديد (Trial QA بدل Auto Review).

كل فولدر مسألة فيه الـ bundle (meta و solution و test و Dockerfile و Title)، وفولدر `agent-runs/` فيه الجولة اللي اتحكم عليها كاملة (الناجح والفاشل)، ومعاه `RUNS.txt` فيه verdict كل run. كل run فيه solution-patch و workspace-diff و trajectory و junit-new و junit-baseline و test-log.

| # | العنوان | الميزة | اتقبلت | اللي عدّى | Sequence length |
|---|---|---|---|---|---|
| 1 | Replace a function while the debugger is paused | `ReplaceFunction(ctx, name, source)` | 18/11/2026 (r15) | Orion #2 بس | 383K |
| 2 | Mock a function while the debugger is paused | `MockFunction(ctx, frame, name, expression)` | 21/11/2026 (r36) | Orion #8 + Vega #11 | 353K |
| 3 | Call functions while the debugger is paused | `Invoke(ctx, frame, expression)` | 22/11/2026 (re-eval 2) | Orion #7 بس | 448K |

---

## 1. Replace a function while the debugger is paused

- **الميزة:** تبدّل FUNC بكود جديد والـ debugger واقف. الكود الجديد بيتعمله compile كأنه مكتوب مكان التعريف القديم. الـ calls اللي بتبدأ بعد كده بتستخدمه، واللي شغالة بتكمل على القديم.
- **الفولدر:** `E:\Olympus\YYousseff\request\Replace a function while the debugger is paused\save\`
- **الـ bundle النهائي:** meta `2516e0e8`، solution `4b19e7e3`، test `bf6955b5`، Dockerfile `5fc07e9a`، Title `612beb23`
- **النتيجة:** challenge `kh72q4t1...` (agent-runs (2)): Orion #2 عدّى لوحده (383K)، Nova 0/4، Vega 0/4.
- **إيه اللي خلّاها تعدّي:** شلنا `var/seen-by-a-running-frame` وحطينا مكانه سيناريوهات VAR جنب loop فيه SORT. الـ diff-fuzz فصل بيها Orion #2 عن Nova #8.
- **ملحوظة:** كانت اتقبلت قبل كده في 8/11. بعد التحديث اتعملها من r4 لـ r15 (SQ مرتين، Plagiarism، و TQ كذا جولة) لحد ما اتقبلت تاني.
- **الجولة:** 12 run (Nova #5-8 و Orion #1-4 و Vega #9-12). اللي عدّى `Orion-2-PASS_VERIFIED_rd776s48y7tw36vcqnradfa4as8jfg56` (junit-new: 9/9 pass).

## 2. Mock a function while the debugger is paused

- **الميزة:** كل call جاي للـ FUNC بيتخطى الـ body ويرجّع expression، وبيتحسب كأنه `RETURN` في أول الـ body. لو بعتّ string فاضي الـ mock بيتشال.
- **الفولدر:** `E:\Olympus\YYousseff\request\ferret-mock\save\`
- **الـ bundle النهائي:** meta v4 `b201e009`، solution `0d138bc9`، test `286473a0`، Dockerfile `d9bd7cec`، base `3dcc1849`
- **النتيجة:** challenge `kh7ft2hazjgp61rgsxrcn6rv898hd6kw`: Orion 1/4 (#8، 353K)، Vega 1/4 (#11)، والباقي FAIL_VERIFIED من غير أي flags.
- **إيه اللي خلّاها تعدّي:** رجّعناها بقواعد 21/11 (Nova مبقاش ليه شرط). اختبار رفض `&&` و `||` (لأن EvaluateFrame بيرفضهم) فصل Orion #8 عن الباقيين. Trial QA طلب اختبار FUNC بـ body فاضي، وده وقّع Vega #9.
- **الجولة:** 8 runs (4 Orion و 4 Vega). الفولدرات مترقمة 1-4 زي الـ zip الأصلي: `Orion-1-PASS_VERIFIED` = Orion #8 على المنصة، و `Vega-1-PASS_VERIFIED` = Vega #11 (التفاصيل في RUNS.txt).

## 3. Call functions while the debugger is paused

- **الميزة:** زي EvaluateFrame بس بيقدر ينادي FUNCs الـ query والـ host functions والـ debugger واقف، كأن الـ query هي اللي نادتهم في المكان اللي الـ frame واقف فيه.
- **الفولدر:** `E:\Olympus\YYousseff\request\Call functions while the debugger is paused\save\`
- **الـ bundle النهائي:** meta `aa521008`، solution `64e77887`، test `9afec66f`، Dockerfile `d9bd7cec`، base `3dcc1849`
- **النتيجة:** challenge `kh75kh0d5qas5n9gk1nmtgv35n8hadg9`: Orion #7 PASS_VERIFIED (448K)، والـ 7 التانيين FAIL_VERIFIED.
- **إيه اللي خلّاها تعدّي:** رجّعنا batch يوم 18/11 (batch-dfcd14f1) بإننا عملنا push للـ meta القديم بالظبط. الصفحة عرضت "Re-eval 8" بـ 38 token. وبعدها Trial QA عدّى بـ 0 blocking.
- **الجولة:** 8 runs (Orion #5-8 و Vega #9-12). اللي عدّى `Orion-7-PASS_VERIFIED_rd7ayy60wbcc5rcyc5z1pkymjh8jp814`.
