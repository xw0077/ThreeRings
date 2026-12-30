package cn.rings.day;
public class SampleReceipt extends android.app.Activity {
    public void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        android.widget.TextView t=new android.widget.TextView(this);
        t.setText("账单详情\n\n模拟早餐店\n-18.50\n\n原价 ¥20.00\n优惠 ¥1.50\n收款方 模拟早餐店\n付款时间 2025-10-18 09:15\n\n申请退款");
        t.setGravity(android.view.Gravity.CENTER);t.setTextSize(22);t.setTextColor(0xff163654);
        setContentView(t);
    }
}