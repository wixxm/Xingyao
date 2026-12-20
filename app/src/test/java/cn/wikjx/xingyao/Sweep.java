package cn.wikjx.xingyao;
public class Sweep {
  public static void main(String[] args) throws Exception {
    int failed=0;
    for(int i=0;i<36;i++) try {
      Dense.check(2900-i*19, 3 + i%3, i%3==0 ? 0 : 300, i%2==0, (i/2%4)*90, true);
    } catch (AssertionError e) {System.out.println("FAILED " + e); failed++;}
    System.out.println("Failure count " + failed);
  }
}
