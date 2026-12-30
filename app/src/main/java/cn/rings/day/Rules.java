package cn.rings.day;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.*;
import java.util.*;
import java.util.regex.*;

final class Rules {
    static long money(String s) {
        if (s == null || !s.trim().matches("\\d{1,8}(\\.\\d{1,2})?")) return -1;
        return new BigDecimal(s.trim()).movePointRight(2).longValueExact();
    }
    static String fmt(long cents) {
        return BigDecimal.valueOf(cents,2).stripTrailingZeros().toPlainString();
    }

    record Result(long cents, boolean clear, String reason, long[] choices, String day) {
        Result(long c,boolean ok,String msg){this(c,ok,msg,new long[0],null);}
    }

    // A receipt is often still visible days later. Fill it in, but let the user verify it.
    private static final Pattern DETAILS=Pattern.compile("账单详情|交易详情|账单记录|账单明细|交易记录|支付详情|付款详情|扣款详情|扣费详情|账单分类|交易单号|商户单号|账单服务|扣费记录|电子回单|交易明细|订单详情|凭证|交易时间|消费时间|扣款时间|扣费时间|申请电子|订单号|付款时间|支付时间");
    private static final Pattern PAYMENT=Pattern.compile("微信支付|支付宝|商户消费|付款方式|支付方式|扣费服务|付款通知|扣[费款]通知|支付通知|消费通知|支出|消费提醒|已扣除|收款方|收款商户|快捷支付|支付给|付款给|扣[费款]金额|实付|自动扣[费款]|付款记录");
    private static final Pattern SUCCESS=Pattern.compile("支付成功|付款成功|扣[费款]成功|消费成功|交易成功|已成功支付|已支付|已付款|已扣[费款]|成功(?:付款|支付|扣费|扣款|消费)");
    private static final Pattern INVALID=Pattern.compile("支付中|处理中|失败|待付款|待支付|等待付款|未(?:完成|成功|支付|付款|扣款)|已取消|已关闭|交易关闭|交易取消|已撤销|(?:支付|交易|订单)超时|验证码|付款码(?!支付)|支付密码");
    private static final Pattern NON_EXPENSE=Pattern.compile(
            "退款[:¥0-9]|退款(?:成功|中|到账|完成|金额|单号|时间|详情|通知)|已(?:部分|全额)?退[款回]|退回成功"
            +"|收款成功|收钱成功|已收款|收到付款|收款到账|资金到账|已到账|入账成功|商家收款|收款金额|对方已付款"
            +"|(?:交易类型|收支类型|交易方向|类型)[:\\s]*(?:收款|收入|转入)|^收款$|^收入$|收入[:+¥]|^\\+¥?\\d"
            +"|收到.{0,10}转账|转账收入|转入|充值|提现|放款|收到红包|发出红包|红包已领取|^红包$",Pattern.MULTILINE);
    private static final Pattern TRANSFER=Pattern.compile("转账|转出|再转一笔");
    private static final Pattern OUTBOUND=Pattern.compile("付款方式|付款账户|扣款方式|转出金额|已转出|转给");
    private static final Pattern TRANSFER_OK=Pattern.compile("交易成功|转账成功|支付成功|转出成功|转账已完成|付款成功");
    private static final Pattern PRIMARY_DATE=Pattern.compile("(?:支付|付款|交易|消费|扣款|扣费|转账)(?:日期|时间)[:\\s]*");
    private static final Pattern CREATED=Pattern.compile("创建时间[:\\s]*");
    private static final String DATE_PART="(20\\d{2})[-年/.](\\d{1,2})[-月/.](\\d{1,2})(?!\\d)";
    private static final Pattern DATE=Pattern.compile(PRIMARY_DATE.pattern()+DATE_PART);
    private static final Pattern CREATED_DATE=Pattern.compile(CREATED.pattern()+DATE_PART);
    private static final Pattern HISTORICAL=Pattern.compile(DATE_PART+"|昨天|昨日|前天|上周|上月|去年|历史记录|聊天记录|聊天详情|聊天信息");
    private static final Pattern SPLIT_MONEY=Pattern.compile("(?:[¥￥]|实付|支付金额|扣费金额|付款金额)[:：\\h]*[0-9０-９]+\\h+[0-9０-９]{2}(?![0-9０-９:：])");
    // A points/coupon credit is often shown under a completed expense.
    private static final Pattern REWARD_CREDIT=Pattern.compile("(?:优惠券|积分|奖励金|会员券|消费券)(?:已经|已)?到账|^\\+\\d+积分$",Pattern.MULTILINE);
    private static final Pattern CAUTION=Pattern.compile("优惠|余额|原价|积分|立减|折扣|返现|节省|抵扣|红包|奖励|减免|手续费|合计|应付");
    private static final String NUM="([0-9]{1,8}(?:\\.[0-9]{1,2})?)(?![0-9.:/]|-\\d|,\\d|年|月|日|点|分|折|%|笔)";
    private static final String PREFIX="[:\\s]*(?:人民币|CNY)?(?:-?¥?|¥-)\\s*";
    private static final Pattern PAID=Pattern.compile("(?:实际支付金额|实际付款金额|实付金额|实付款|实付|实际支付|实际付款|实扣金额|实际扣款|扣款金额|扣费金额)"+PREFIX+NUM);
    private static final Pattern CHARGED=Pattern.compile("(?:支付金额|付款金额|消费金额|交易金额|支出金额|交易金额\\(元\\)|支付金额\\(元\\)|消费支出|(?:^|\\n)金额|支付成功|付款成功|成功付款|已成功支付|已付款|已支付|已扣款|已扣费|扣款成功|扣费成功|成功扣款|支出)"+PREFIX+NUM);
    private static final Pattern CURRENCY=Pattern.compile("(?<![+])(?:¥-?|人民币|CNY)\\s*"+NUM+"|(?<![0-9.,+])"+NUM+"元");
    private static final Pattern NEGATIVE=Pattern.compile("(?<![0-9.,:/+])(?:-¥?|¥-)\\s*"+NUM+"(?=元|\\s|$|[\\u4e00-\\u9fff])");
    private static final Pattern DECIMAL=Pattern.compile("^(\\d{1,8}\\.\\d{2})$",Pattern.MULTILINE);

    static String normalize(String raw) {
        return Normalizer.normalize(raw,Normalizer.Form.NFKC)
                .replaceAll("(?<=\\d)\\h+(?=\\d{1,2}:\\d{2})","\n")
                .replaceAll("[−–—﹣]","-").replaceAll("(?m)^一(?=\\d+\\.\\d\\d$)","-").replaceAll("[\\p{Z}\\t\\u200b\\ufeff]","")
                .replaceAll("[\\r\\n]+","\n").replaceAll("(?<=\\d),(?=\\d{3}(?:\\D|$))","")
                .replaceAll("(?<=\\d)。(?!\\D)(?=\\d{2}(?!\\d))",".").trim();
    }

    private static String date(String text) {
        Matcher m=DATE.matcher(text);
        if(!m.find()){
            if(PRIMARY_DATE.matcher(text).find()||!DETAILS.matcher(text).find())return null;
            m=CREATED_DATE.matcher(text);
            if(!m.find())return null;
        }
        try{
            LocalDate d=LocalDate.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)));
            return d.isAfter(LocalDate.now())||m.find()?null:d.toString();
        }catch(DateTimeException e){return null;}
    }
    private static Set<Long> amounts(Pattern p,String s) {
        Set<Long> found=new LinkedHashSet<>();
        Matcher m=p.matcher(s);
        while(m.find()&&found.size()<12){
            long a=money(m.group(1)!=null?m.group(1):m.group(2));
            if(a>0)found.add(a);
        }
        return found;
    }

    private static long[] options(Set<Long> all){
        return all.size()>1?all.stream().limit(6).mapToLong(Long::longValue).toArray():new long[0];
    }
    private static boolean zero(Pattern pattern,String text) {
        Matcher m=pattern.matcher(text);
        while(m.find())if(money(m.group(1))==0)return true;
        return false;
    }
    private static boolean multipleSuccess(String s){
        Matcher m=SUCCESS.matcher(s);
        return m.find() && m.find();
    }
    static boolean notificationEvidence(String raw){
        String s=normalize(raw);
        return SUCCESS.matcher(s).find()||PAID.matcher(s).find()||CHARGED.matcher(s).find()
            ||Pattern.compile("付款给|支付给|扣费凭证|消费提醒|扣款通知|扣费通知|支付凭证").matcher(s).find();
    }
    static Result parse(String raw) {
        String s=normalize(raw);
        if(s.isEmpty())return new Result(0,false,"画面没有可读文字。请检查截屏权限或手动填写");
        boolean success=SUCCESS.matcher(s).find();
        boolean detail=DETAILS.matcher(s).find();
        boolean transfer=TRANSFER.matcher(s).find();
        boolean payment=PAYMENT.matcher(s).find();
        boolean context=success||detail||payment;
        boolean reward=REWARD_CREDIT.matcher(s).find();
        String status=reward?REWARD_CREDIT.matcher(s).replaceAll(""):s;
        if(INVALID.matcher(status).find())return new Result(0,false,"交易状态异常或尚未完成，请核对后再记");
        if(NON_EXPENSE.matcher(status).find())return new Result(0,false,"可能是收款、退款或资金划转，未记支出");
        if(SPLIT_MONEY.matcher(raw).find())return new Result(0,false,"金额数字分开了，请核对小数点并手动填写");
        String day=date(s);
        boolean fallbackDate=day!=null&&!PRIMARY_DATE.matcher(s).find();
        if(zero(PAID,s)||(!PAID.matcher(s).find()&&zero(CHARGED,s)))return new Result(0,false,"实付金额为零，未扣预算",new long[0],day);
        Set<Long> paid=amounts(PAID,s),charges=amounts(CHARGED,s),debits=amounts(NEGATIVE,s);
        Set<Long> all=new LinkedHashSet<>(paid);
        all.addAll(debits);
        all.addAll(charges);
        Set<Long> currency=amounts(CURRENCY,s);
        all.addAll(currency);
        if(context)all.addAll(amounts(DECIMAL,s));

        // A transfer can be a purchase or a move between accounts. Never auto-post.
        if(transfer){
            if(!detail || !TRANSFER_OK.matcher(s).find())
                return new Result(0,false,"请打开已完成的转出账单，核对后再计入消费");
            boolean explicitDebit=debits.size()==1;
            boolean missingSign=debits.isEmpty() && OUTBOUND.matcher(s).find() && all.size()==1
                    && (!amounts(DECIMAL,s).isEmpty()||!CAUTION.matcher(s).find());
            long value=explicitDebit?debits.iterator().next():missingSign?all.iterator().next():0;
            String hint=value>0
                ? (explicitDebit?"识别到转出":"疑似转出，请核对方向")+"。"+(fallbackDate?"已填创建日期，":"")+"仅消费时确认记账"
                : "转账方向或金额不明确，请核对后填写";
            return new Result(value,false,hint,value>0?new long[0]:options(all),day);
        }
        if(all.isEmpty())return new Result(0,false,context?"已找到付款信息，金额看不清，请手动填写":"没有读到金额。请显示完整账单后重试，或手动填写",new long[0],day);
        // A single explicit net amount outranks an original price or discount. An isolated
        // negative amount on a detail page is useful, but it is never proof by itself.
        boolean exact=paid.size()==1 && (debits.isEmpty()||debits.equals(paid));
        boolean debit=paid.isEmpty() && debits.size()==1 && detail && (charges.isEmpty()||charges.equals(debits));
        long selected=exact?paid.iterator().next():debit?debits.iterator().next():all.size()==1?all.iterator().next():0;
        long[] choices=options(all);
        if(selected==0)return new Result(0,false,"发现多个金额，请点选实付金额",choices,day);
        boolean sensitive=s.contains("退款")||s.contains("到账")||s.contains("转入")||s.contains("收入")||s.contains("收钱")||s.contains("红包")||s.contains("取消")||s.contains("待扣款")||s.contains("通知中心")||s.contains("通知栏")||s.contains("付款码")||s.contains("扣费通知")||s.contains("扣款通知")||s.contains("付款通知");
        boolean clear=success&&!detail&&!sensitive&&!reward&&!HISTORICAL.matcher(s).find()&&!PRIMARY_DATE.matcher(s).find()&&!CREATED.matcher(s).find() && !multipleSuccess(s)
                && (exact||(all.size()==1&&!CAUTION.matcher(s).find()
                    &&(!charges.isEmpty()||!currency.isEmpty())));
        if(clear)return new Result(selected,true,exact?"已识别实付金额":"已识别付款金额",choices,day);
        String hint=detail?"已读到账单，请核对金额和交易日期":context?"已提取候选金额，请核对实际支出":"仅识别到金额，请确认这是消费";
        return new Result(selected,false,hint,choices,day);
    }
}