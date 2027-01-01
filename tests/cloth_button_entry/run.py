"""Isolated API/optional-dependency regression; no game, Gradle or resource pack required."""
from pathlib import Path
import shutil
import subprocess
import tempfile

repo = Path(__file__).resolve().parents[2]
production = repo / "common/src/main/java/cn/jstxjf_/rte/scripting/util/client"
package = "cn/jstxjf_/rte/scripting/util/client"

def cloth_interface():
    source = (production / "IScreen.java").read_text(encoding="utf-8")
    start = source.index("    interface ClothConfig2 {")
    depth = 0
    begun = False
    for index in range(start, len(source)):
        char = source[index]
        if char == "{":
            depth += 1
            begun = True
        elif char == "}":
            depth -= 1
            if begun and depth == 0:
                return source[start:index+1]
    raise AssertionError("No ClothConfig2 interface")

sources = {
    package+"/IScreen.java": """package cn.jstxjf_.rte.scripting.util.client;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.*;
public interface IScreen {
"""+cloth_interface()+"\n}",
    "net/minecraft/network/chat/Component.java": """package net.minecraft.network.chat;
public class Component {
  public static Component literal(String ignored){return new Component();}
}""",
    "net/minecraft/client/gui/GuiGraphics.java": """package net.minecraft.client.gui;
public class GuiGraphics {}""",
    "net/minecraft/client/gui/components/Button.java": """package net.minecraft.client.gui.components;
import net.minecraft.client.gui.GuiGraphics;
public class Button {
  public boolean active=true;
  public int x,y,renders;
  public void setX(int value){x=value;}
  public void setY(int value){y=value;}
  public void render(GuiGraphics graphics,int mx,int my,float delta){renders++;}
}""",
    "me/shedaniel/clothconfig2/gui/entries/TooltipListEntry.java": """package me.shedaniel.clothconfig2.gui.entries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Supplier;
public abstract class TooltipListEntry<T> {
  public boolean editable=true;
  public int renders;
  public final boolean requiresRestart;
  public final Supplier<Optional<Component[]>> tooltip;
  protected TooltipListEntry(Component name,Supplier<Optional<Component[]>> tooltip,boolean restart){this.tooltip=tooltip;requiresRestart=restart;}
  public boolean isEditable(){return editable;}
  public abstract List<?> children();
  public abstract List<?> narratables();
  public abstract boolean isEdited();
  public abstract T getValue();
  public abstract Optional<T> getDefaultValue();
  public abstract void save();
  public void render(GuiGraphics graphics,int i,int y,int x,int w,int h,int mx,int my,boolean hover,float delta){renders++;}
}""",
    package+"/ButtonEntryTest.java": """package cn.jstxjf_.rte.scripting.util.client;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class ButtonEntryTest {
  static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);}
  public static void main(String[] args){
    Button button=new Button();int[] calls={0};
    Object created=IScreen.ClothConfig2.newButtonListEntry(Component.literal("test"),button,(entry,b,i,y,x,w,h,mx,my,hover,delta)->{
      calls[0]++;
      check(b==button&&entry instanceof ScriptButtonEntry,"processor identities");
      check(i==2&&y==31&&x==17&&w==80&&h==18&&mx==20&&my==22&&hover&&delta==0.5f,"processor argument order");
      b.setX(x+4);
    },null,true);
    ScriptButtonEntry entry=(ScriptButtonEntry) created;
    check(entry.requiresRestart&&entry.tooltip.get().isEmpty(),"restart and optional tooltip");
    check(entry.children().equals(List.of(button))&&entry.narratables().equals(List.of(button)),"widget and narration forwarding");
    check(!entry.isEdited()&&entry.getValue().isEmpty()&&entry.getDefaultValue().isEmpty(),"no saved value");
    entry.render(new GuiGraphics(),2,31,17,80,18,20,22,true,0.5f);
    check(calls[0]==1&&button.x==21&&button.y==31&&button.renders==1&&entry.renders==1,"render forwarding");
    entry.editable=false;
    entry.render(new GuiGraphics(),2,31,17,80,18,20,22,true,0.5f);
    check(!button.active&&calls[0]==2&&button.renders==2,"editability");
    entry.save();
    System.out.println("ButtonEntryTest OK");
  }
}""",
    package+"/AbsentTest.java": """package cn.jstxjf_.rte.scripting.util.client;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
public final class AbsentTest {
  public static void main(String[] args){
    try{
      IScreen.ClothConfig2.newButtonListEntry(Component.literal("test"),new Button(),null,null,false);
      throw new AssertionError("optional library absent");
    }catch(IllegalStateException expected){
      if(!expected.getMessage().contains("Cloth Config"))throw expected;
    }
    System.out.println("AbsentTest OK; optional library not linked");
  }
}"""
}

with tempfile.TemporaryDirectory(prefix="rte-cloth-button-") as tmp:
    root = Path(tmp)
    for file, source in sources.items():
        dest = root / file
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(source, encoding="utf-8")
    shutil.copyfile(production / "ScriptButtonEntry.java", root / package / "ScriptButtonEntry.java")
    out = root / "out"
    subprocess.run(["javac", "--release", "17", "-encoding", "UTF-8", "-d", str(out)] +
                   [str(p) for p in root.rglob("*.java")], check=True)
    subprocess.run(["java", "-cp", str(out), package.replace("/", ".")+".ButtonEntryTest"], check=True)
    absent = root / "absent"
    for name in ("cn", "net"):
        shutil.copytree(out / name, absent / name)
    subprocess.run(["java", "-cp", str(absent), package.replace("/", ".")+".AbsentTest"], check=True)