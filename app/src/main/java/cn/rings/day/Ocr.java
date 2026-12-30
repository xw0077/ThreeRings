package cn.rings.day;

import android.graphics.Rect;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import java.util.*;
import java.util.function.Consumer;

final class Ocr {
    // ML Kit can emit all of the left column before the amounts in the right column.
    // Rebuild the visual reading order. Keep a boundary between adjacent fields.
    static String readingOrder(Text text){
        List<Text.Line> lines=new ArrayList<>();
        for(Text.TextBlock block:text.getTextBlocks())for(Text.Line line:block.getLines()){
            if(line.getBoundingBox()==null)return text.getText();
            lines.add(line);
        }
        lines.sort(Comparator.comparingInt(l->l.getBoundingBox().centerY()));
        StringBuilder out=new StringBuilder();
        int start=0;
        while(start<lines.size()){
            Rect first=lines.get(start).getBoundingBox();
            int end=start+1;
            while(end<lines.size()){
                Rect next=lines.get(end).getBoundingBox();
                if(next.centerY()-first.centerY()>Math.min(first.height(),next.height())*0.55f)break;
                end++;
            }
            lines.subList(start,end).sort(Comparator.comparingInt(l->l.getBoundingBox().left));
            for(int k=start;k<end;k++)out.append(lines.get(k).getText()).append('\n');
            start=end;
        }
        return out.length()==0?text.getText():out.toString();
    }
    static void scan(InputImage img,Consumer<Rules.Result> done){
        TextRecognizer reader=TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());
        reader.process(img).addOnCompleteListener(t->{
            reader.close();
            done.accept(t.isSuccessful()?Rules.parse(readingOrder(t.getResult())):new Rules.Result(0,false,"文字识别失败"));
        });
    }
}