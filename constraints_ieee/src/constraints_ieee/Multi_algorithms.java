package constraints_ieee;

/*
Created: Dr Ali Abduallah Ali Hassan (23 July 2020)
  Constraints Implementations for:
   1. Jaya
   2. Sine Cosine
   3. Flower Pollination
   4. Late Acceptance Hill Climbing
   5. Cuckoo Search
   6. Whale Optimization Algorithm
   

   -i x,x,x,x -t s -c p-q
    x= input parameter values
    s= interaction strength
    p-q = forbidden tuples
    
    CREATED BY ALI HASSAN
    7. Q-learning Whale Optimization Algorithm
    8. Q-learning Whale Optimization Algorithm with Monte-Carlo acceptance probability 
    
    to run: go to Run -> Run configurations -> Arguments tab -> Insert input in Program Arguments field.
    Example: CCA(6, 2^10, F), where F = {(C1,2, C2,1, C3,1, C8,1, C9,1, C10,1)}
    Input should be -i 2,2,2,2,2,2,2,2,2,2 -t 6 -c 1-2-4-14-16-18
    
    Example 2: CCA(2, 3^4, F), where F = {(C2,2, C3,1), (C2,3, C4,2), (C1,3, C3,2), (C1,2, C2,1, C4,3)}
    Input should be -i 3,3,3,3 -t 2 -c 4-6 5-10 2-7 1-3-11
    ----------------------------------
    |    | P1   | P2   | P3   | P4   |
    ----------------------------------
    | V1 | c1,1 | c2,1 | c3,1 | c4,1 |
    |    | 0    | 3    | 6    | 9    |
    ----------------------------------
    | V2 | c1,2 | c2,2 | c3,2 | c4,2 |
    |    | 1    | 4    | 7    | 10   |
    ----------------------------------
    | V3 | c1,3 | c2,3 | c3,3 | c4,3 |
    |    | 2    | 5    | 8    | 11   |
    ----------------------------------
 */


import java.util.*; 

public class Multi_algorithms
 {
    private static CombinationGenerator x;    
    private static PairGenerator z;
    static int t_value=0;
    static boolean complete=false;
    static boolean display_help = false;
    static boolean generate_exhaustive = false;
    static boolean constraints = false;
    static int no_of_parameter = 0;
    static String binary_setting;
    static int data[];
    static ArrayList<String> binary_cmd_list = new ArrayList<String>();
    static ArrayList<String> interaction_element_list = new ArrayList<String>();
    static ArrayList<String> final_test_suite_list = new ArrayList<String>();
    static ArrayList<String> history_memory = new ArrayList<String>();
    static ArrayList<String> constraints_list = new ArrayList<String>();
    static int overall_best_weight;
    static int memory_size = 100; //90 length of history (population size)
    static int iteration=125; // maximum number of iterations
    static int input_length;
    static float pertubation_probability = (float) 0.25;
    static float direction_probability = (float) 0.5;
    static int UB,LB;
    static int v_item[];
    static int v_param[];
    static String constraints_str;
    static int max_attempt=5000;

   // Sine Cosine variable
    static double r1;
    static double magnitude=10;
    
  // WoA variable
    static double a;
    static double a_max=2;
    static double A;
    static double k_;
    static double C;
    static double b=5; // constant
    static double r_;
    
    // Flower variable
    static double pa=0.8;
    
    // Cuckoo variable
    static double p_=0.2;
    
    public static void main (String[] args) {
    int best = Integer.MAX_VALUE;;
    double avg = 0.0;
    int runs = 10;
    for(int run=0; run<runs; run++)
    {
     // reads the command line options
     for (int i=0;i<args.length;i++)
       {
            if (args[i].equals("-i")) 
                {
                    
                    String data_string = new String();
                    // specify data values
                    if (i + 1 < args.length) 
                     {
                        i++;
                        data_string = args[i];
                       // System.out.println("Parameters & Values => " + data_string);
                     }
                    String[] result = data_string.split(",");
                    data = new int[result.length];
                    
                    UB = 0;
                    LB = 0;
                    for (int d = 0; d < result.length; d++) 
                     {
                        data[d] = Integer.parseInt(result[d]);
                        if (data[d]>UB)
                            UB=data[d];
                        else if (data[d]<LB)
                            LB = data[d];
                             
                     }
                    
                    // variable setup for constraints processing
                    // v_item and v_param
                    int no_value_item=0;
                    for (int x=0;x<data.length;x++)
                     {
                        no_value_item=no_value_item+data[x];
                     }  
                      
                   // System.out.println ("No of Value Items = "+no_value_item);
                    
                    v_item=new int [no_value_item];
                    v_param=new int [no_value_item];
                  
                    
                    
                    int itr=0;
                    // populate v_item and v_param
                    for (int x=0;x<data.length;x++)
                     {
                        for (int y=0;y<data[x];y++)
                          { 
                            v_item[itr]=y;
                            v_param[itr]=x;
                            itr++;
                          }  
                     }  
                   
              }
            else if (args[i].equals ("-t"))
              {
                //uniform_tway=true;
                // specify t value
                if (i+1<args.length)
                 {
                  i++;
                  t_value=Integer.parseInt(args[i]);
                 // System.out.println ("Interaction Strength (t) => "+t_value);

                  if (t_value>6)
                   {
                    System.out.println ("Only t=6 is supported.");
                    System.exit (0);
                   }
                 }
              }
            else if (args[i].equals ("-c"))
            {
               constraints=true;
               if (i+1<args.length)
                  {
                   i++;
                   constraints_str = args[i];
                  }
             //  System.out.println ("Constraints definition = "+constraints_str);
            }
            else if (args[i].equals ("-h"))
              {
                display_help=true;
              }
      
       }
       
       generate_interaction_elements();
       generate_binary_list();  
//       System.out.println ("Interaction size (original)= "+interaction_element_list.size());

       // preprosessing - remove constraints from interaction elements 
       if (constraints)
           {
               String[] result=constraints_str.split(",");
               for (int k=0;k<result.length;k++)
                {
                  String idv_constraints=process_individual_constraints_definition(result[k]);
                 // System.out.println (idv_constraints);
                  constraints_list.add(idv_constraints);
                }
             //  System.out.println ("Removing Constraints from Interaction Elements ....");
               //display_list ("Constraints List",constraints_list);
               //System.out.println("Constraint size = "+constraints_list.size());
               remove_constraints_from_interaction_elements();
           }   
            
//       System.out.println ("Interaction size (after constraints preprocessing)= "+interaction_element_list.size());
      
     // search_LAHC();
      // search_SineCosine();
    // search_Jaya();
      // search_FlowerPollination();
//      search_WOA();
//      search_QWOA();
      search_QWOA_MC();
      // search_Cuckoo();
      
//       display_list ("Interaction Element List (after generation)",interaction_element_list);
       display_list ("Final Suite List",final_test_suite_list);
       
       int count = run+1;
       avg += final_test_suite_list.size();
       if(final_test_suite_list.size()<best) {
       	best = final_test_suite_list.size();
       }
       System.out.println("run " + count + ": "+ final_test_suite_list.size()); 
       final_test_suite_list.clear();
       constraints_list.clear();
       interaction_element_list.clear();
       binary_cmd_list.clear();
       history_memory.clear();
    }
    
    
    System.out.println("Best Size = " + best + " *** Mean Size = " + avg/runs);
    
      
}


  //*****************************************************************
  //           DISPLAY COMMAND LINE HELP
  //*****************************************************************
   private final static void display_command_line_help ()
    {
      System.out.println ("\n\n\t------------------------------");
      System.out.println ("\t    COMMAND LINE USAGE");
      System.out.println ("\t------------------------------");
      System.out.println("\t-h Display help");
      System.out.println("\t-e Display exhaustive (up to t=10)");
      System.out.println("\t-i <input1, input2,...inputN >");
      System.out.println("\t-c <var1:var2:..varN,...>");
      System.out.println("\t-t <2>");
      System.out.println("\t-m <maximum iteration per search>");
      System.out.println("\t-------------------------------\n");
    }
  //*****************************************************************
  //           DISPLAY ANY STRING ARRAY LIST
  //*****************************************************************
   private final static void display_list (String title, ArrayList<String> list)
    {
     int i=1;
     System.out.println (title);
     for (Iterator it = list.iterator(); it.hasNext(); )
     {
       String s = (String)it.next();  // Downcasting is required pre Java 5.
       System.out.println ("i = "+i + "->"+s);
       i++;
     }
     if (i==0)
        System.out.println("The given list is empty.");
    }

   //*****************************************************************
   //           ADD SEEDED TEST CASE TO FINAL TEST SUITE LIST
   //           REMOVE FROM INTERACTION ELEMENT LIST THE COVERED INTERACTIONS
   //*****************************************************************
   private final static void add_seeding_test_case (ArrayList<String> seeding_list,
                                                    ArrayList<String> final_test_suite_list)
    {
     for (Iterator it = seeding_list.iterator(); it.hasNext(); )
      {
        String s = (String)it.next();  // Downcasting is required pre Java 5.
        // add seeded test case from seeding list
        System.out.println ("Seeded test case added =>"+s);
        final_test_suite_list.add (s);
        remove_interaction(s, interaction_element_list);
      }
    }

 //*****************************************************************  
 //           GENERATE BINARY LIST
 //*****************************************************************
   private static void generate_binary_list()
{
 
        int indices [] = new int[data.length];
        int temp_pair [] = new int[data.length];
        String s = "";
        x = new CombinationGenerator(data.length,t_value);
        int pair[] = new int[data.length];
        int tot;

        
        for(int i=0; i<pair.length ; i++)
           pair[i]=0;
	
        while(x.hasMore ()) 
        {

          indices = x.getNext ();
   
          for(int i=0; i<pair.length ; i++)
	     pair[i]=0;
		
          //print pairs
          for (int i = 0; i < indices.length; i++) 
            {
              pair[indices[i]] = indices[i]+1;
              pair[indices[i]] = 1;
            
             }
     
          tot = pair.length;
          s = "";
          for(int i=0;i<pair.length;i++)
           {
             temp_pair[i] = pair[i];
           
             if (i != tot-1)
                s=s+Integer.toString(temp_pair[i])+"";
             else
                s=s+Integer.toString(temp_pair[i]);
      
           }
              
         binary_cmd_list.add(s); 
    
        }
     
    }

     
  //*****************************************************************
  //           GENERATE INTERACTION ELEMENTS
  //*****************************************************************       
   public static void generate_interaction_elements()
    {
       PairGenerator pg = new PairGenerator(data,t_value);
       int tot=0;
       String s="";
       String key="";

       while(pg.hasMore())
           {
              int[] tt = pg.getNext();
              tot=tt.length;
               s=""; 
               key="";
               for(int i=0;i<tt.length;i++)
                  {
                    
                    if (i!=tot-1)
                    {   
                      if (tt[i]==-1)
                        key=key+"0";
                      else 
                        key=key+"1";
                       s=s+Integer.toString(tt[i])+":";
                    }  
                    else
                    {   
                      if (tt[i]==-1)
                        key=key+"0";
                      else 
                        key=key+"1";  
                      s=s+Integer.toString(tt[i]);
                     }  
                  }
               interaction_element_list.add(s);
               
//               if (map.get(key) == null) 
//                   map.put(key, new ArrayList<String>());
//               map.get(key).add(s);
//               ie_size++;
           }
    }
  
   //*****************************************************************
   //           GENERATE FINAL TEST SUITE
   //*****************************************************************
   private final static void  generate_final_test_suite (ArrayList<String> binary_cmd_list,
                                                         ArrayList<String> final_test_suite_list)
    {
     overall_best_weight = binary_cmd_list.size();
     System.out.println ("Maximum weight11 => "+overall_best_weight);
     for (Iterator it = binary_cmd_list.iterator(); it.hasNext(); )
     {
       String s = (String)it.next();  // Downcasting is required pre Java 5.

       append_test_case (s, final_test_suite_list);
     }
    }


   //*****************************************************************
   //           APPEND TESTS INTO FINAL TEST SUITE
   //           WEIGHT IS CHECKED TO ENSURE OPTIMALITY
   //           BUT WITH MAX NO OF TRIES
   //*****************************************************************
   private final static void append_test_case (String binary_setting,
                                                ArrayList<String> final_test_suite_list)
    {
     int t =0;
     //determine t

     for (int i=0;i<binary_setting.length();i++)
          if (binary_setting.charAt(i)=='1') t++;

    // copy the combinatorial matrix
      int[] comb=new int[ t];
      int index=0;

      for (int i=0;i<binary_setting.length();i++)
        if(binary_setting.charAt(i)=='1') comb[index++]=data[i];

      //System.out.println(t+"-Way Elements for setting => "+binary_setting);
      if (t==2)
        {//for (int hm=0 ;hm<20;hm++)
          for (int i=0;i<comb[0];i++)
            for (int j=0;j<comb[1];j++)
              {
                 // rearrange data correctly
                 int [] item = new int [data.length];
                 boolean stop =false;
                 boolean skip_test_case=false;
                 String current_test_case =new String("");
                 String previous_test_case = new String("");
                 int iteration = 0;

                 int layer=1;
                   for (int z=0;z<data.length;z++)
                    {
                      if (binary_setting.charAt(z)=='1')
                       {
                         if (layer==1)
                           item[z]=i;
                         else if (layer==2)
                           item[z]=j;
                         layer++;
                       }
                      else
                       {
                         // Creates an integer random number
                        //  int random_no =  0 + (int)(Math.random() * (data[z]));
                        // item[z]=random_no;
                         Random generator = new Random();
              	         item[z]=generator.nextInt(data[z]);
                       }
                   }

                   for (int z=0;z<data.length;z++)
                   {
                     if (z>0)
                       current_test_case = current_test_case +":"+item[z];
                     else
                       current_test_case = "" + item[z];
                   }

                    if (!final_test_suite_list.contains(current_test_case))
                    final_test_suite_list.add (current_test_case);
                   remove_interaction (current_test_case,interaction_element_list);
              }
           
         }
      
            // and so forth for other t,.........

    }

   //*****************************************************************
   //                 CHECK WEIGHT
   //*****************************************************************
    public static int check_weight(String test_case)
     {
       int weight=0;
       int i=0;
       String covered_interaction [] = new String [binary_cmd_list.size()];
       // break test case into parts
       for (Iterator it = binary_cmd_list.iterator(); it.hasNext(); )
       {
         String s = (String)it.next();  // Downcasting is required pre Java 5.
         String s_val="";
         String r_val="";
         for (int j=0;j<s.length();j++)
           {
             if (s.charAt(j)=='0')
               s_val="-1";
             else
               {
                 String[] result = test_case.split(":");
                 for (int x=0; x<result.length; x++)
                    if (x==j) s_val=""+result[x];
               }
             if (j<(s.length()-1))
                r_val=r_val+s_val+":";
             else
                r_val=r_val+s_val;

          }

         covered_interaction[i]=r_val;
       //System.out.println ("covered_interaction"+covered_interaction[i]);
         i++;
       }

     for (int z=0;z<covered_interaction.length;z++)
      {
        for (Iterator it = interaction_element_list.iterator(); it.hasNext(); )
         {
          String s = (String)it.next();  // Downcasting is required pre Java 5.
          if (covered_interaction[z].equals(s))
          weight++;
        }
     }
    //System.out.println(weight);

    return (weight);
  }

  //*****************************************************************
  //                 REMOVE INTERACTION
  //*****************************************************************
  public static void remove_interaction(String test_case,
                                        ArrayList<String> interaction_element_list )
   {
    int i=0;
    String covered_interaction [] = new String [binary_cmd_list.size()];
    // break test case into parts
    for (Iterator it = binary_cmd_list.iterator(); it.hasNext(); )
     {
       String s = (String)it.next();  // Downcasting is required pre Java 5.
       String s_val="";
       String r_val="";
       for (int j=0;j<s.length();j++)
        {
          if (s.charAt(j)=='0')
                s_val="-1";
          else
           {
             String[] result = test_case.split(":");
             for (int x=0; x<result.length; x++)
               if (x==j) s_val=""+result[x];
           }
          if (j<(s.length()-1))
             r_val=r_val+s_val+":";
          else
             r_val=r_val+s_val;

       }

       covered_interaction[i]=r_val;
      // System.out.println ("covered " + covered_interaction[i]);
      // System.out.println ("s_val " + s_val);
       i++;
     }

     for (int z=0;z<covered_interaction.length;z++)
      {
       interaction_element_list.remove(covered_interaction[z]);
      }
  }
  
  //*****************************************************************
  //        GENERATE RANDOM INTEGER BETWEEN 2 NUMBERS
  //*****************************************************************
  public static int getIntegerRandomNumberBetween(int from, int to) 
  {
    if (from < to)
        return from + new Random().nextInt(Math.abs(to - from));
    return from - new Random().nextInt(Math.abs(to - from));
  }
  //*****************************************************************
  //             GENERATE NEIGHBOUR
  //*****************************************************************
 public static String generate_neighbour (String interaction_element)
 {
     String neighbour_test_case ="";
     String indv="";
     
     String [] m = interaction_element.split (":");
     for (int z=0;z<m.length;z++)
       {
           if (m[z].trim().equals("-1"))
           {
             Random generator = new Random();
             indv=Integer.toString(generator.nextInt(data[z]));
           }
           else
             indv=m[z];
              
           if (z>0)
             neighbour_test_case = neighbour_test_case +":"+indv;
           else
             neighbour_test_case = neighbour_test_case + indv;
        }
        
     return (neighbour_test_case);
 }    
 
 
 
//*****************************************************************
//   FIND DIFFERENCE BETWEEN TEST CASES
//*****************************************************************

 public static int find_hamming_distance(String tc, String best_tc)
  {
      int difference = 0;
      if (tc.length()!=best_tc.length())
          difference = -1;
      else
      {
        for (int x=0;x<tc.length();x++)
        {
          if (tc.charAt(x)!= best_tc.charAt(x))
             difference++; 
        }  
      }  
      
      return difference;
  }
 
//***************************************************************** 
//         CUMMULATIVE HAMMING DISTANCE SUITE
//*****************************************************************
public static int generate_cumulative_hamming_distance_suite_(String tc)
 {
     int total=0; 
     for (int i=0;i<final_test_suite_list.size();i++)
     {
       String s = final_test_suite_list.get(i);
       int dist = find_hamming_distance(tc,s);
       total=total+dist;
     }
     
    return total; 
     
 }       
  
//***************************************************************** 
//                 GENERATE RANDOM NUMBER BETWEEN TWO NUMBERS
//*****************************************************************
 public static double getDoubleRandomNumberBetween(double numberOne, double numberTwo)
    {

     double rand = (double) Math.random();
     double highRange = Math.max(numberOne, numberTwo);
     double lowRange = Math.min(numberOne, numberTwo);

     double lowRand = (double) Math.floor(rand-1);
     double highRand = (double) Math.ceil(rand+1);

     double genRand = (highRange-lowRange)*((rand-lowRand)/(highRand-lowRand))+lowRange;

     return genRand;
   } 

//***************************************************************** 
//                 PERTUBATE SOLUTION - INTENSIFICATION
//*****************************************************************
 public static String pertubate_solution1 (String current_tc)
  {
     
     //pertubation function 
      String ie[] = current_tc.split(":");
      /*for (int x=0;x<ie.length;x++)
       {       
         //double p = getFloatRandomNumberBetween(0,1);
         Random rndm = new Random();
         float p =rndm.nextFloat();
         
         if (p<=pertubation_probability)
          {
            int item = Integer.parseInt(ie[x]);
            if (item==data[x]-1) // cyclic or reverse behaviour
                item=0;
            else
                item++;
            
            ie[x]= Integer.toString(item);
          }        
       } */
      
    for (int x=0;x<ie.length;x++)
       {       
         boolean move_up;
         boolean change;      
         //double p_m = getFloatRandomNumberBetween(0,1);
         Random rndm1 = new Random();
         float p =rndm1.nextFloat();
        
         Random rndm2 = new Random();
         float q =rndm2.nextFloat();
        
         if (q<=pertubation_probability)
           change=true; 
         else
           change=false;
         
         if (p<=direction_probability)
           move_up=true; 
         else
           move_up=false;
         
         if (change)
            {
              if (move_up)
              {   
                int item = Integer.parseInt(ie[x]);
                if (item==data[x]-1) // cyclic or reverse behaviour
                  item=0;
                else
                  item++;
              
                ie[x]= Integer.toString(item);
              }
            else
              {
               int item = Integer.parseInt(ie[x]);
               if (item==0) // cyclic or reverse behaviour
                 item=data[x]-1;
               else
                 item--;
              
               ie[x]= Integer.toString(item);
            }  
          }
       }
      
          
          // reconstruct test case
        String perturbed_tc="";
        for (int x=0;x<ie.length;x++)
         {   
           if (x>0)
             perturbed_tc = perturbed_tc +":"+ie[x];
           else
             perturbed_tc = ie[x];
         }
       
       return (perturbed_tc); 
  }      


 
//***************************************************************** 
//                 GAMMA HELPER FUNCTION - LEVY FLIGHT
//*****************************************************************
 public static double logGamma(double x) 
   {
      double tmp = (x - 0.5) * Math.log(x + 4.5) - (x + 4.5);
      double ser = 1.0 + 76.18009173    / (x + 0)   - 86.50532033    / (x + 1)
                       + 24.01409822    / (x + 2)   -  1.231739516   / (x + 3)
                       +  0.00120858003 / (x + 4)   -  0.00000536382 / (x + 5);
      return tmp + Math.log(ser * Math.sqrt(2 * Math.PI));
   }
  

//***************************************************************** 
//                 GAMMA FUNCTION - LEVY FLIGHT
//*****************************************************************
 public static double gamma(double x) 
   { 
     return Math.exp(logGamma(x)); 
   }
 
//***************************************************************** 
//                 LEVY FLIGHT - small unpredictable step+long jump
//*****************************************************************   
 public static int LevyFlight() 
   {  
      
      double beta=3/2;
      double sigma=Math.pow(gamma(1+beta)*Math.sin(Math.PI*beta/2)/(gamma((1+beta)/2)*beta*Math.pow(2,((beta-1)/2))),(1/beta)); 
      double u,v;
      Random randn = new Random();
        
       u=randn.nextGaussian()*sigma;
       v=randn.nextGaussian();
     
       //System.out.println (u);
       //System.out.println (v);
       double step= u/(Math.pow(Math.abs(v),(1/beta))) ;
       
      return ((int)(Math.round(step)));
   }
 
 

//***************************************************************** 
//                 PERTUBATE SOLUTION - INTENSIFICATION
//*****************************************************************
 public static String pertubate_solution2 (String current_tc)
  {
     
     //pertubation function 
      String ie[] = current_tc.split(":");
     
      Random rndm3 = new Random();
      int val = rndm3.nextInt(ie.length);
        
           
      int item = Integer.parseInt(ie[val]);
      item=item+LevyFlight();

      
      if (item>=data[val]-1) // cyclic or reverse behaviour
             item=0; 
              //item=data[x]-1;
       if (item<=0) // cyclic or reverse behaviour
             item=data[val]-1;
                //item=0;
      ie[val]= Integer.toString(item);
          
       // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<ie.length;x++)
        {   
           if (x>0)
             perturbed_tc = perturbed_tc +":"+ie[x];
           else
             perturbed_tc = ie[x];
        }
       
       return (perturbed_tc); 
  }

 
 /////////////////////////////////////////////////////////////
  //  GENERATE RANDOM SEQUENCE
  /////////////////////////////////////////////////////////////
  public static String generate_random_sequence (String sequence)
    {
        String new_sequence="";
        String [] item =sequence.split(",");

        int[] ar = new int[item.length];
        int d, tmp;
        Random generator = new Random();

        // assign each number seq to an array
        for (int i=0; i<item.length; i++)
            ar[i]=Integer.parseInt(item[i]);

         for (int i=0;i<item.length;i++)
         {
           d = i+generator.nextInt(item.length-i);
           tmp = ar[i];
           ar[i]=ar[d];
           ar[d]=tmp;
         }  
         
         // reconstruct new sequences
         for (int i=0; i<item.length;i++)
          if (i<item.length-1)
            new_sequence=new_sequence+Integer.toString(ar[i])+",";
          else
            new_sequence=new_sequence+Integer.toString(ar[i]);

         return new_sequence;

    }
    
 //*****************************************************************
 //                 GENERATE RANDOM TEST CASE
  //*****************************************************************
 public static String generate_random_test_case()
 {
     
     String random_test_case ="";
     String indv="";
      
     for (int z=0;z<data.length;z++)
       {
           Random generator = new Random();
           indv=Integer.toString(generator.nextInt(data[z]));
           if (z>0)
             random_test_case = random_test_case +":"+indv;
           else
             random_test_case = random_test_case + indv;
        }
     
     /*int max_size =interaction_element_list.size();
     Random generator = new Random();
     int index_pair=generator.nextInt(max_size);
      
     
     String s = interaction_element_list.get(index_pair);
     String [] m = s.split (":");
     
     for (int z=0;z<m.length;z++)
       {
           if (m[z].trim().equals("-1"))
           {
             generator = new Random();
             indv=Integer.toString(generator.nextInt(data[z]));
           }
           else
             indv=m[z];
              
           if (z>0)
             random_test_case = random_test_case +":"+indv;
           else
             random_test_case = random_test_case + indv;
        }*/
        
        
     return (random_test_case);
 }    

//***************************************************************** 
//                 GET INDEX FOR MIN WEIGHT FROM HISTORY MEMORY
//*****************************************************************
 public static int get_index_min_weight(ArrayList<String> history_memory)
  {
   int min_weight= binary_cmd_list.size();
   int index=0;
   
   for (int z=0;z<history_memory.size();z++)
    {
      String[] memory = history_memory.get(z).split("=");
      int w = Integer.parseInt(memory[1]);
      if (w<min_weight)
        { 
          min_weight=w;
          index=z;
        }  
    }    
   return (index);      
  }


 
 
//***************************************************************** 
//                 GET BEST TEST CASE FROM MEMORY
//*****************************************************************

 public static String get_best_test_case (ArrayList<String> history_memory)
  {
    int b_weight=0;
    String best_tc="";
    String tc="";
    for (int z=0;z<history_memory.size();z++)
    {
      String[] memory = history_memory.get(z).split("=");
      tc = memory[0];
      if (!contain_constraints (tc)) // check for constraints
       {   
        int w = Integer.parseInt(memory[1]);
        if (w==overall_best_weight)
        {  
         best_tc=memory[0];
         break;  
        }    
        else if (w>b_weight)
         { 
          b_weight=w;
          best_tc=memory[0];
         }
       } 
    }    
   return (best_tc); 
  }       
 
 
  //****************************************************************
  // MERGE ELEMENTS - interaction element with constraint tuples 
  //   returns interaction element match 
  //   returns NULL if no match 
  //****************************************************************
   public static String decompose_interaction_elements (String s1,String s2)
   {
     String value = new String ("NULL");
     String v = new String();
     
     // interaction element
     String[] result1 = s1.split(":");
    
     // constraint tuple    
     String[] result2 = s2.split(":");
     
     for (int x=0; x<result1.length; x++)
     {
        if (result1[x].equals(result2[x]))
          {
            if (x==0)
               v = result1[x];
            else
               v = v +":" + result1[x];
          }
        
        else if (result1[x].equals("-1"))
            {
              if (x==0)
               v = result1[x];
            else
               v = v +":" + result1[x];     
            }
        
        else
            {
              v="NULL";
              break;
            }
         
     }

     value=v;
     return value;
   }
 
  //*****************************************************************
  //        PROCESS CONSTRAINTS INPUT INTO OUR FORMAT
  //*****************************************************************
   public static String process_individual_constraints_definition (String constraints_def)
     {
       int my_list[]=new int[data.length];
       
       // setup constraints array to
       // be converted to string later
       for (int i=0;i<data.length;i++)
           my_list[i]=-1;
        
      
       String[] my_val =constraints_def.split("-");
       
       for (int k=0;k<my_val.length;k++)
        {   
          int idx=Integer.parseInt(my_val[k]);
          my_list[v_param[idx]]=v_item[idx];
        }  
       
       // construct constraints string
       String c_str="";
       for (int i=0;i<data.length;i++)
        {
          if (i<data.length-1)
            c_str=c_str+Integer.toString(my_list[i])+":";
          else
            c_str=c_str+Integer.toString(my_list[i]);  
        }
       
       return c_str;
     }     
   
  //*****************************************************************
  //                 CHECK FOR CONSTRAINTS
  //*****************************************************************
   public static boolean contain_constraints (String tc)
   {
     int iteration_size = constraints_list.size();
     boolean status=false;
     
     String v = new String();
          
     for (int i=0;i<iteration_size;i++)
     {
        String constraints_tuple =  constraints_list.get(i);
        String[] result1 = constraints_tuple.split(":");
        String[] result2 = tc.split(":");
    
        for (int x=0; x<result1.length; x++)
        {
           if (result1[x].equals(result2[x]))
            {
             if (x==0)
               v = result1[x];
             else
               v = v +":" + result1[x];
            }
        
          else if (result1[x].equals("-1"))
            {
              if (x==0)
               v = result1[x];
            else
               v = v +":" + result1[x];     
            }
          else
            {
              v="";
            }
        }  
        if (v.equals(constraints_tuple))
            { 
              status =true;
              break;
            }  
        
     }
     
     return status;
   }
  
  //*****************************************************************
  //      REMOVE CONSTRAINTS FROM INTERACTION ELEMENTS
  //*****************************************************************
  public static void remove_constraints_from_interaction_elements()
          
  {
     int iteration_element_size = interaction_element_list.size();
     int constraints_list_size = constraints_list.size();
     ArrayList<String> to_remove_tuple = new ArrayList<String>();
            
     for (int i=0;i<iteration_element_size;i++)
       {          
          String interaction_element =  interaction_element_list.get(i);
          for(int j=0;j<constraints_list_size;j++)
           {
             String constraints_tuple = constraints_list.get(j);
             String result_merge = decompose_interaction_elements (interaction_element,constraints_tuple);
             /*System.out.println ("Interaction element "+interaction_element);
             System.out.println ("Constraints tuple   "+constraints_tuple);
             System.out.println ("Merging result      "+result_merge);
             System.out.println ("--------------------------------------");*/
             if (interaction_element.trim().equals(result_merge.trim()))
                to_remove_tuple.add(interaction_element); 
           }

        }
       
     int to_remove_tuple_size = to_remove_tuple.size();
     for (int k=0;k<to_remove_tuple_size;k++)
     {
     
      String tuple = to_remove_tuple.get(k);
      interaction_element_list.remove(tuple);
      //System.out.println ("Unwanted Tuple = "+tuple);
     }
      
  }    
  
//*****************************************************************  
//       UPDATE OVERALL WEIGHT
//*****************************************************************          
  
 public static void update_overall_weight()
 {
     String tc;
     int w;
     for (int idx=0;idx< memory_size;idx++)
      {
         String[] memory = history_memory.get(idx).split("=");
         tc=memory[0];
         w=check_weight(tc);
         if (w==0)
          {
            tc=generate_random_test_case();
            w=check_weight(tc);
          }  
         history_memory.set(idx,tc+"="+w);   
      } 
     
 }     
 
//*****************************************************************  
//         FIND BEST TEST CASE
//*****************************************************************          
 public static String get_best_test_case_()
  {
    int b_weight=0;
    String best_tc="";
    String tc="";
    int a=0;
    int b=0;
    int c=0;
    int d=0;
    
    
    for (int z=0;z<memory_size;z++)
    {
        String[] memory = history_memory.get(z).split("=");
        tc=memory[0];
        if (!contain_constraints(tc))
        {  
          int w =Integer.parseInt(memory[1]);;
        
          if (w>b_weight) 
          {
            b_weight=w;
            best_tc=tc;
          }
          else if (w==b_weight)
          {      
            a=generate_cumulative_hamming_distance_suite_(tc);
            b=generate_cumulative_hamming_distance_suite_(best_tc);
       
            if (a<b)
             {
              int w_tc = check_weight(tc);
              if (w_tc==b_weight)
               { 
                 b_weight=w;
                 best_tc=tc;
                }
             }
           }
         }   
    }
   return (best_tc);
  }

 
  //*****************************************************************
  //         FIND INDEX POOR TEST CASE
  //***************************************************************** 
 public static int find_index_poor_test_case()  
 {
      String poor_tc="";
      int poor_weight=Integer.MAX_VALUE;
      int index_poor=0;
      for (int idx=0;idx< memory_size;idx++)
      {
         String[] memory = history_memory.get(idx).split("=");
         String current_tc=memory[0];
         int weight_current_tc=Integer.parseInt(memory[1]);
         
         if (idx==0)
         {
             index_poor=0;
             poor_tc=current_tc;
             poor_weight=weight_current_tc;
         }
         
         if (weight_current_tc<poor_weight)
         {
             index_poor=idx;
             poor_tc=current_tc;
             poor_weight=weight_current_tc;
             
         }          
     }    
     return index_poor;
 }
 
  //*****************************************************************
  //         FIND POOR TEST CASE
  //***************************************************************** 
 public static String find_poor_test_case()  
 {
      String poor_tc="";
      int poor_weight=Integer.MAX_VALUE;
      
      for (int idx=0;idx< memory_size;idx++)
      {
         String[] memory = history_memory.get(idx).split("=");
         String current_tc=memory[0];
         int weight_current_tc=Integer.parseInt(memory[1]);
         
         if (idx==0)
         {
             poor_tc=current_tc;
             poor_weight=weight_current_tc;
         }
         
         if (weight_current_tc<poor_weight)
         {
             poor_tc=current_tc;
             poor_weight=weight_current_tc;
             
         }          
     }    
     
     return poor_tc;
 }


  //*****************************************************************
  //         FIND BEST TEST CASE
  //***************************************************************** 
 public static String find_best_test_case()  
 {
      String best_tc="";
      int best_weight=-Integer.MAX_VALUE;
      
      for (int idx=0;idx< memory_size;idx++)
      {
         String[] memory = history_memory.get(idx).split("=");
         String current_tc=memory[0];
         int weight_current_tc=Integer.parseInt(memory[1]);
         
         if (idx==0)
         {
             best_tc=current_tc;
             best_weight=weight_current_tc;
         }
         
         if (weight_current_tc>best_weight)
         {
             best_tc=current_tc;
             best_weight=weight_current_tc;
             
         }          
     }    
     
     return best_tc;
 }

 
  //*****************************************************************
  //         SEARCH USING JAYA
  //*****************************************************************
 public static void search_Jaya()
 {
    String current_tc="";
    int weight_current_tc=0;
    String new_tc="";
    int weight_new_tc=0;
    String best_tc="";
    String poor_tc="";
    
    // initialize population in history memory
    int loop=0;
    while (loop<memory_size)
      {
         String tc=generate_random_test_case();     
         // check tc does not contain constrai nts
         // will generate another candidate tc instead
         if (!contain_constraints(tc))
           {  
            int cur_weight = check_weight(tc);
            String memory=tc+"="+cur_weight;
            history_memory.add(memory);
            loop++;
           } 
       } 
   
  int count_tc=0;    
  best_tc=find_best_test_case();
  poor_tc=find_poor_test_case();
  while (!interaction_element_list.isEmpty()) 
  {    
     
     for (loop=0;loop<iteration;loop++)
     {  
       r1= magnitude - (int)(loop*magnitude/iteration); 
       for (int idx=0;idx< memory_size;idx++)
         {  
           String[] memory = history_memory.get(idx).split("=");
           current_tc=memory[0];
           weight_current_tc=Integer.parseInt(memory[1]);        
           Random r = new Random();
           int attempt=0;
           boolean exit_loop=false;
           while(exit_loop!=true)
             {  
               new_tc=generate_jaya(current_tc,best_tc,poor_tc); 
               weight_new_tc=check_weight(new_tc);
                
               if (!contain_constraints(new_tc))
                   exit_loop=true;
               
               attempt++;
               if (attempt>max_attempt)
                {  
                  System.out.println ("Non converging. Exiting program");
                  System.exit(0);
                } 
             }  
           
            if (weight_current_tc<weight_new_tc)
             {
               // System.out.println ("Memory updated with better values");
                String pop_value=new_tc+"="+weight_new_tc;
                history_memory.set(idx,pop_value); //population
             } 
            
          }

      }
        best_tc=get_best_test_case_(); 
      //  System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
        final_test_suite_list.add (best_tc);
        remove_interaction (best_tc,interaction_element_list);
        update_overall_weight();
       // System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
        count_tc++;

    }  
 }       
         
         
  //*****************************************************************
  //         JAYA OPERATOR
  //*****************************************************************
 public static String generate_jaya(String current_tc, String best_tc,String poor_tc)
  {
        
      Random rnd = new Random();
  
      int offset;
      int w_c=check_weight(current_tc);
      int w_b=check_weight(best_tc);
      int w_p=check_weight(poor_tc);
      
      offset =(int)Math.ceil((rnd.nextDouble()*(w_b-w_c))-(rnd.nextDouble()*(w_c-w_p)));
      if (offset<=0)
        offset=rnd.nextInt(data.length);
            
      if (offset>data.length)
          offset = data.length;
            
      String ie[] = current_tc.split (":");
      String new_sequence="";
      for (int i=0;i<ie.length;i++)
        { 
         if (i<ie.length-1)
            new_sequence=new_sequence+Integer.toString(i)+",";
          else
            new_sequence=new_sequence+Integer.toString(i);
        }
            
     new_sequence = generate_random_sequence(new_sequence); 
     String idx[] = new_sequence.split(",");
  
     for (int i=0;i<offset;i++)
      {
         int index = Integer.parseInt(idx[i]);
         int item = Integer.parseInt(ie[index]);
           
         Random rndm3 = new Random();
         int displacement=rndm3.nextInt(data[index]);
         item = displacement;
         ie[index]= Integer.toString(item);        
      }
          
       String reconstruct_tc="";
       for (int x=0;x<data.length;x++)
           if (x>0)
             reconstruct_tc = reconstruct_tc +":"+ie[x];
           else
             reconstruct_tc = ie[x];
      return reconstruct_tc;         
  }   
 
 
  //*****************************************************************
  //         SEARCH USING CUCKOO SEARCH
  //*****************************************************************
 public static void search_Cuckoo()
 {
    
    String current_tc="";
    int weight_current_tc=0;
    String new_tc="";
    int weight_new_tc=0;
    String best_tc="";
    String poor_tc="";
    
    // initialize population in history memory
    int loop=0;
    while (loop<memory_size)
      {
         
         String tc=generate_random_test_case();     
         // check tc does not contain constrai nts
         // will generate another candidate tc instead
         if (!contain_constraints(tc))
           {  
            int cur_weight = check_weight(tc);
            String memory=tc+"="+cur_weight;
            history_memory.add(memory);
            loop++;
           } 
       } 
   
  int count_tc=0;    
  while (!interaction_element_list.isEmpty()) 
  {         
     for (loop=0;loop<iteration;loop++)
     {  
       for (int idx=0;idx< memory_size;idx++)
         {  
           String[] memory = history_memory.get(idx).split("=");
           current_tc=memory[0];
           weight_current_tc=Integer.parseInt(memory[1]);        

           int attempt=0;
           boolean exit_loop=false;
           while(exit_loop!=true)
             {  
               new_tc=generate_cuckoo(current_tc); 
               weight_new_tc=check_weight(new_tc);
               if (!contain_constraints(new_tc))
                   exit_loop=true;
               
              attempt++;
               if (attempt>max_attempt)
                {  
                  System.out.println ("Non converging. Exiting program");
                  System.exit(0);
                } 
             }  
           
            if (weight_current_tc<weight_new_tc)
             {
              //  System.out.println ("Memory updated with better values");
                String pop_value=new_tc+"="+weight_new_tc;
                history_memory.set(idx,pop_value); //population
             } 
            
          }
       
       int limit=(int)(p_*iteration);    
       for (int x =0;x<limit;x++)
         {      
           int attempt=0;
           boolean exit_loop=false;
           int idx_poor_tc=find_index_poor_test_case();
           String[] memory = history_memory.get(idx_poor_tc).split("=");
           current_tc=memory[0];
           weight_current_tc=Integer.parseInt(memory[1]);       
              
           while(exit_loop!=true)
             {  
               new_tc=generate_random_test_case(); 
               weight_new_tc=check_weight(new_tc);
           
              if (!contain_constraints(new_tc))
                   exit_loop=true;
               
               attempt++;
               if (attempt>max_attempt)
                {  
                  System.out.println ("Non converging. Exiting program");
                  System.exit(0);
                } 
             }
             if (weight_current_tc<weight_new_tc)
                {
                //  System.out.println ("Memory updated with better values");
                  String pop_value=new_tc+"="+weight_new_tc;
                  history_memory.set(idx_poor_tc,pop_value);
                }
         }

      }
      best_tc=get_best_test_case_(); 
     // System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
      final_test_suite_list.add (best_tc);
      remove_interaction (best_tc,interaction_element_list);
      update_overall_weight();
    //  System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
      count_tc++;

    }  
 }       
         
  //*****************************************************************
  //         CUCKOO OPERATOR
  //*****************************************************************
 public static String generate_cuckoo(String current_tc)
  {
     int item;
     Random rnd = new Random();
     String [] m_new_tc = current_tc.split(":");
      for (int z=0;z<m_new_tc.length;z++)
     {   
        item = Integer.parseInt(m_new_tc[z])+(int)1^LevyFlight();                
        if (item>data[z]-1)
         {
            item= rnd.nextInt(data[z]);
         }
        if (item<0)
         {
            item= rnd.nextInt(data[z]);
         } 
        
        m_new_tc[z]= Integer.toString(item);
      }  
     
      String reconstruct_tc="";
      for (int x=0;x<data.length;x++)
        if (x>0)
          reconstruct_tc = reconstruct_tc +":"+m_new_tc[x];
        else
          reconstruct_tc = m_new_tc[x];
      return reconstruct_tc;         
  }   
 
//*****************************************************************
 //         SEARCH USING WOA
 //*****************************************************************
 public static void search_WOA()
 {
    String current_tc="";
    int weight_current_tc=0;
    String new_tc="";
    int weight_new_tc=0;
    String best_tc="";
    memory_size = 90; //population size
    
    // initialize population in history memory
    int loop=0;
    while (loop<memory_size)
      {
         
         String tc=generate_random_test_case();     
         // check tc does not contain constraints
         // will generate another candidate tc instead
         if (!contain_constraints(tc))
           {  
            int cur_weight = check_weight(tc);
            String memory=tc+"="+cur_weight;
            history_memory.add(memory); // generate population
            loop++;
           } 
       } 
   
  int count_tc=0;
 // display_list("pop",history_memory);
  
  while (!interaction_element_list.isEmpty()) 
  {    
     
     for (loop=0;loop<iteration;loop++)
     { 
       a=a_max - (int)(loop*a_max/iteration);   
       for (int idx=0;idx< memory_size;idx++)
         {
           String[] memory = history_memory.get(idx).split("=");
           current_tc=memory[0];
           weight_current_tc=Integer.parseInt(memory[1]);        
           int attempt=0;
           boolean exit_loop=false;
           while(exit_loop!=true)
             {
               Random rnd = new Random(); 
               r_=rnd.nextDouble();
               A=2*a*r_ -a;
               C=2*r_; 
               k_=180*getDoubleRandomNumberBetween(-1.0,1.0)/Math.PI;              
               double p1=rnd.nextDouble();  
               if (p1<0.5)
                {           
                  if (Math.abs(A)<1.0)  
                  {
                     String random_tc="";
                     rnd =new Random();  
                    
                     // find random tc from memory size
                     int l=rnd.nextInt(memory_size);
	             while (l==idx)
	                {
		          l=rnd.nextInt(memory_size);
	   	          if (l!=idx)
                           break;
                         }  
                      memory = history_memory.get(l).split("=");
                      random_tc=memory[0];
                      
                      new_tc=generate_encircle_prey1(current_tc,random_tc);
                      weight_new_tc=check_weight(new_tc);
                  }
                  else //if (Math.abs(A)>=1.0)
                  {
                      best_tc=find_best_test_case();
                      new_tc=generate_encircle_prey2(current_tc,best_tc);
                      weight_new_tc=check_weight(new_tc);
                  }   
                } 
               else //if (p1>=0.5)     
                { 
                      best_tc=find_best_test_case();
                      new_tc=generate_bubble_net(current_tc,best_tc);
                      weight_new_tc=check_weight(new_tc);
                }
                
               if (!contain_constraints(new_tc))
                   exit_loop=true;
               
               attempt++;
               if (attempt>max_attempt)
                {  
                  System.out.println ("Non converging. Exiting program");
                  System.exit(0);
                } 
             }  
           
            if (weight_new_tc>weight_current_tc)
             {
               // System.out.println ("Memory updated with better values");
                String pop_value=new_tc+"="+weight_new_tc;
                history_memory.set(idx,pop_value);
             } 
            
          }

       }
       best_tc=get_best_test_case_(); 
      // System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
       final_test_suite_list.add (best_tc);
//       System.out.println(interaction_element_list.size()); // t-tuple
       remove_interaction (best_tc,interaction_element_list);
       update_overall_weight();
     //  System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
       count_tc++;

    }  
  //display_list("pop akhir",history_memory);
  
  
 }
 
//*****************************************************************
//         SEARCH USING Q-learning WOA
//*****************************************************************
public static void search_QWOA()
{
   String current_tc="";
   int weight_current_tc=0;
   String new_tc="";
   int weight_new_tc=0;
   String best_tc="";
  // memory_size = 90; //population size
   
   // initialize population in history memory
   int loop=0;
   while (loop<memory_size)
     {
        
        String tc=generate_random_test_case();     
        // check tc does not contain constraints
        // will generate another candidate tc instead
        if (!contain_constraints(tc))
          {  
           int cur_weight = check_weight(tc);
           String memory=tc+"="+cur_weight;
           history_memory.add(memory); // generate population
           loop++;
          } 
      } 
  
 int count_tc=0;
// display_list("pop",history_memory);
 
//Q-LEARNING INITIALIZATION============================================
 int reward; // solution improved = 1; no improvement = -1
 int stateNo =3;
 int actionNo =3;
 double current_state = 0, next_state;
 int current_state_id = 0, current_action_id = 0;
 int episode = 0;
 double [][] Q = new double [stateNo][actionNo];
 for (int i = 0; i < stateNo; i++){ 
      for(int j = 0; j < actionNo; j++){
           Q[i][j] = 0; // initializing Q-table to 0
       }
 }
 //=====END OF INITIALIZATION ===================
 
 while (!interaction_element_list.isEmpty()) 
 {    
    
    for (loop=0;loop<iteration;loop++) // the maximum number of iterations Loop
    { 
      a=a_max - (int)(loop*a_max/iteration);   // EQ5 linearly decreased from 2 to 0
      
      for (int idx=0;idx< memory_size;idx++) // the population size loop
        {
    	 // a=a_max - (int)(idx*a_max/memory_size);   // EQ5 linearly decreased from 2 to 0
          String[] memory = history_memory.get(idx).split("=");
          current_tc=memory[0];
          weight_current_tc=Integer.parseInt(memory[1]);        
          int attempt=0;
          boolean exit_loop=false;
          
          //======= Q-LEARNING =======
          reward = 0; // reseting the reward at each run
  		  
    		if(episode<1) { // first episode is exploration where states are selected randomly
  			
  			current_state_id = (int) (Math.random()*stateNo);
  			current_action_id = (int) (Math.random()*actionNo);
  			
  			current_state = Q[current_state_id][current_action_id];
  		} 
    		//=======END Q-LEARNING =========
          
          while(exit_loop!=true) // to exit loop if solution is converge to forbidden combinations
            {
              Random rnd = new Random(); 
              r_=rnd.nextDouble();
              A=2*a*r_ -a;
              C=2*r_; 
              k_=180*getDoubleRandomNumberBetween(-1.0,1.0)/Math.PI;              
              double p1=rnd.nextDouble();  
              
              if(current_action_id == 0) { // using shrinking mechanism
            	  best_tc=find_best_test_case();
                  new_tc=generate_encircle_prey2(current_tc,best_tc);
                  weight_new_tc=check_weight(new_tc);
        			}
              else if (current_action_id == 1) { // using spiral-shaped path 
            	  best_tc=find_best_test_case();
                  new_tc=generate_bubble_net(current_tc,best_tc);
                  weight_new_tc=check_weight(new_tc);
        			}
              else if(current_action_id == 2) { // exploration phase
            	  String random_tc="";
                  rnd =new Random();  
                 
                  // find random tc from memory size
                  int l=rnd.nextInt(memory_size);
	             while (l==idx)
	                {
		          l=rnd.nextInt(memory_size);
	   	          if (l!=idx)
                        break;
                      }  
                   memory = history_memory.get(l).split("=");
                   random_tc=memory[0];
                   
                   new_tc=generate_encircle_prey1(current_tc,random_tc);
                   weight_new_tc=check_weight(new_tc);
        			}             
               
              if (!contain_constraints(new_tc))
                  exit_loop=true;
              
              attempt++;
              if (attempt>max_attempt)
               {  
                 System.out.println ("Non converging. Exiting program");
                 System.exit(0);
               } 
            }  
          
           if (weight_new_tc>weight_current_tc)
            {
              // System.out.println ("Memory updated with better values");
               String pop_value=new_tc+"="+weight_new_tc;
               history_memory.set(idx,pop_value);
               reward = 1;// for Q-learning, reward for improved solution
            }
           
           //===== Q-LEARNING ==============
           if(reward == 0) {reward = -1;} // for Q-learning, reward for no improvement
   		  
			 // Q-LEARNING STEPS
			 // 1. select next state based on the best action for current state from Q-table 
    		  int next_state_id = current_action_id;
			 // 2. // selecting best next action
    		  double maxValue = Q[next_state_id][0]; 
    		  int next_action_id = 0;
    		  for(int q =1; q<actionNo; q++) {
    			  if(maxValue<Q[next_state_id][q]) {
    				  maxValue = Q[next_state_id][q];
    				  next_action_id = q;
			 		}
			 	}
    		  next_state = Q[next_state_id][next_action_id];
			 // 2. get the maximum Q-value for the next state
			 // 3. update the Q-table using Q = Q + alpha * (R + gamma * Max(next state, all actions) - Q)
    		  double alpha = 1 - (0.9 *(idx/memory_size)); //Learning rate
    		  double gamma = 0.85; //  discount rate or Eagerness, 0 looks in the near future, 1 looks in the distant future
    		  Q[current_state_id][current_action_id] = current_state + alpha * (reward + gamma * maxValue) - current_state;
			 // 4. update current state
    		  current_state = next_state;
    		  current_state_id = next_state_id;
    		  current_action_id = next_action_id;
           
         } // end of population size loop

      } // end of maximum number of iteration loop
    
    
      best_tc=get_best_test_case_(); 
     // System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
      final_test_suite_list.add (best_tc);
      remove_interaction (best_tc,interaction_element_list);
      update_overall_weight();
    //  System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
      count_tc++;

   }  
 //display_list("pop akhir",history_memory);
 
 
}
//*****************************************************************
//SEARCH USING Q-learning WOA with Monte-Carlo Acceptance Probability
//*****************************************************************
public static void search_QWOA_MC()
{
   String current_tc="";
   int weight_current_tc=0;
   String new_tc="";
   int weight_new_tc=0;
   String best_tc="";
   int no_improvemnt = 0; // no-improving counter
   int successive_no_improvement = 1; // a successive non-improving counter
   int max_no_improvement = 20;
  // memory_size = 90; //population size
   
   // initialize population in history memory
   int loop=0;
   while (loop<memory_size)
     {
        
        String tc=generate_random_test_case();     
        // check tc does not contain constraints
        // will generate another candidate tc instead
        if (!contain_constraints(tc))
          {  
           int cur_weight = check_weight(tc);
           String memory=tc+"="+cur_weight;
           history_memory.add(memory); // generate population
           loop++;
          } 
      } 
  
 int count_tc=0;
// display_list("pop",history_memory);
 
//Q-LEARNING INITIALIZATION============================================
 int reward; // solution improved = 1; no improvement = -1
 int stateNo =3;
 int actionNo =3;
 double current_state = 0, next_state;
 int current_state_id = 0, current_action_id = 0;
 int episode = 0;
 double [][] Q = new double [stateNo][actionNo];
 for (int i = 0; i < stateNo; i++){ 
      for(int j = 0; j < actionNo; j++){
           Q[i][j] = 0; // initializing Q-table to 0
       }
 }
 //=====END OF INITIALIZATION ===================
 
 while (!interaction_element_list.isEmpty()) 
 {    
    
    for (loop=0;loop<iteration;loop++) // the maximum number of iterations Loop
    { 
      a=a_max - (int)(loop*a_max/iteration);   // EQ5 linearly decreased from 2 to 0
      
      for (int idx=0;idx< memory_size;idx++) // the population size loop
        {
    	 // a=a_max - (int)(idx*a_max/memory_size);   // EQ5 linearly decreased from 2 to 0
          String[] memory = history_memory.get(idx).split("=");
          current_tc=memory[0];
          weight_current_tc=Integer.parseInt(memory[1]);        
          int attempt=0;
          boolean exit_loop=false;
          
          //======= Q-LEARNING =======
          reward = 0; // reseting the reward at each run
  		  
    		if(episode<1) { // first episode is exploration where states are selected randomly
  			
  			current_state_id = (int) (Math.random()*stateNo);
  			current_action_id = (int) (Math.random()*actionNo);
  			
  			current_state = Q[current_state_id][current_action_id];
  		} 
    		//=======END Q-LEARNING =========
          
          while(exit_loop!=true) // to exit loop if solution is converge to forbidden combinations
            {
              Random rnd = new Random(); 
              r_=rnd.nextDouble();
              A=2*a*r_ -a;
              C=2*r_; 
              k_=180*getDoubleRandomNumberBetween(-1.0,1.0)/Math.PI;              
              double p1=rnd.nextDouble();  
              
              if(current_action_id == 0) { // using shrinking mechanism
            	  best_tc=find_best_test_case();
                  new_tc=generate_encircle_prey2(current_tc,best_tc);
                  weight_new_tc=check_weight(new_tc);
        			}
              else if (current_action_id == 1) { // using spiral-shaped path 
            	  best_tc=find_best_test_case();
                  new_tc=generate_bubble_net(current_tc,best_tc);
                  weight_new_tc=check_weight(new_tc);
        			}
              else if(current_action_id == 2) { // exploration phase
            	  String random_tc="";
                  rnd =new Random();  
                 
                  // find random tc from memory size
                  int l=rnd.nextInt(memory_size);
	             while (l==idx)
	                {
		          l=rnd.nextInt(memory_size);
	   	          if (l!=idx)
                        break;
                      }  
                   memory = history_memory.get(l).split("=");
                   random_tc=memory[0];
                   
                   new_tc=generate_encircle_prey1(current_tc,random_tc);
                   weight_new_tc=check_weight(new_tc);
        			}             
               
              if (!contain_constraints(new_tc))
                  exit_loop=true;
              
              attempt++;
              if (attempt>max_attempt)
               {  
                 System.out.println ("Non converging. Exiting program");
                 System.exit(0);
               } 
            }  
          
           if (weight_new_tc>weight_current_tc)
            {
              // System.out.println ("Memory updated with better values");
               String pop_value=new_tc+"="+weight_new_tc;
               history_memory.set(idx,pop_value);
               reward = 1;// for Q-learning, reward for improved solution
               no_improvemnt = 0;
   			   successive_no_improvement = 1;
            }
           else { // applying accepting probability to accept worst solution
        	   int dis = weight_current_tc - weight_new_tc;
        	   double rand = Math.random();
   			   double e = Math.exp(-dis*loop/successive_no_improvement);  
   			   if(rand >= e) {
   				String pop_value=new_tc+"="+weight_new_tc;
                history_memory.set(idx,pop_value);
                successive_no_improvement = 1; 
				no_improvemnt = 0;
   			   }
   			   else {
   				  no_improvemnt++;
				  if(no_improvemnt == max_no_improvement) {
					  successive_no_improvement++;
					  no_improvemnt =0;
				  }
   			   }
           }
           
           //===== Q-LEARNING ==============
           if(reward == 0) {reward = -1;} // for Q-learning, reward for no improvement
   		  
			 // Q-LEARNING STEPS
			 // 1. select next state based on the best action for current state from Q-table 
    		  int next_state_id = current_action_id;
			 // 2. // selecting best next action
    		  double maxValue = Q[next_state_id][0]; 
    		  int next_action_id = 0;
    		  for(int q =1; q<actionNo; q++) {
    			  if(maxValue<Q[next_state_id][q]) {
    				  maxValue = Q[next_state_id][q];
    				  next_action_id = q;
			 		}
			 	}
    		  next_state = Q[next_state_id][next_action_id];
			 // 2. get the maximum Q-value for the next state
			 // 3. update the Q-table using Q = Q + alpha * (R + gamma * Max(next state, all actions) - Q)
    		  double alpha = 1 - (0.9 *(idx/memory_size)); //Learning rate
    		  double gamma = 0.85; //  discount rate or Eagerness, 0 looks in the near future, 1 looks in the distant future
    		  Q[current_state_id][current_action_id] = current_state + alpha * (reward + gamma * maxValue) - current_state;
			 // 4. update current state
    		  current_state = next_state;
    		  current_state_id = next_state_id;
    		  current_action_id = next_action_id;
           
         } // end of population size loop

      } // end of maximum number of iteration loop
    
    
      best_tc=get_best_test_case_(); 
     // System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
      final_test_suite_list.add (best_tc);
//      System.out.println(interaction_element_list.size()); // t-tuple
      remove_interaction (best_tc,interaction_element_list);
      update_overall_weight();
    //  System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
      count_tc++;

   }
 
}
 
//*****************************************************************
//         ENCIRCLE PREY1 OPERATOR
//*****************************************************************
 public static String generate_encircle_prey1 (String current_tc, String random_tc)
   {
     int item;
     Random rnd = new Random();
     String [] m_new_tc = current_tc.split(":");
     String [] m_random_tc = random_tc.split (":");
     for (int z=0;z<m_new_tc.length;z++)
     {   
        r_=rnd.nextDouble(); 
        A=2*a*r_ -a;
        C=2*r_;
        int D=(int)Math.ceil((C*Integer.parseInt(m_random_tc[z])-Integer.parseInt(m_new_tc[z])));
        item = Integer.parseInt(m_random_tc[z])-(int)A*D;                
        if (item>data[z]-1)
         {
            item= rnd.nextInt(data[z]);
         }
        if (item<0)
         {
            item= rnd.nextInt(data[z]);
         } 
        
        m_new_tc[z]= Integer.toString(item);
      }  
     
     // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<m_new_tc.length;x++)
        {
           if (x>0)
             perturbed_tc = perturbed_tc +":"+m_new_tc[x];
           else
             perturbed_tc = m_new_tc[x];
        }

          
     return perturbed_tc;
   }
   
//*****************************************************************
//         ENCIRCLE PREY2 OPERATOR
//*****************************************************************
 public static String generate_encircle_prey2 (String current_tc, String best_tc)
   {
     int item;
     Random rnd = new Random();
     String [] m_new_tc = current_tc.split(":");
     String [] m_best_tc = best_tc.split (":");
     for (int z=0;z<m_new_tc.length;z++)
     { 
        r_=rnd.nextDouble(); 
        A=2*a*r_ -a;
        C=2*r_;
        int D=(int)Math.ceil((C*Integer.parseInt(m_best_tc[z])-Integer.parseInt(m_new_tc[z])));
        item = Integer.parseInt(m_best_tc[z])-(int)A*D;         
        if (item>data[z]-1)
         {
           item= rnd.nextInt(data[z]);
         }
        if (item<0)
         {
           item= rnd.nextInt(data[z]);
         } 
        
        m_new_tc[z]= Integer.toString(item);
      }  
     
     // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<m_new_tc.length;x++)
        {
           if (x>0)
             perturbed_tc = perturbed_tc +":"+m_new_tc[x];
           else
             perturbed_tc = m_new_tc[x];
        }

          
     return perturbed_tc;
   }
   
 
//*****************************************************************
//         BUBBLE NET OPERATOR
//*****************************************************************
 public static String generate_bubble_net (String current_tc, String best_tc)
   {
     int item;
     Random rnd = new Random();
     String [] m_new_tc = current_tc.split(":");
     String [] m_best_tc = best_tc.split (":");
     for (int z=0;z<m_new_tc.length;z++)
     {   
        r_=rnd.nextDouble(); 
        C=2*r_;
        k_=180*getDoubleRandomNumberBetween(-1.0,1.0)/Math.PI;                             
        int B=(int)Math.ceil((C*Integer.parseInt(m_best_tc[z])-Integer.parseInt(m_new_tc[z])));
        item = Integer.parseInt(m_best_tc[z])+(int)(B*Math.exp(b*k_)*Math.cos(2*Math.PI*k_));         
        
        if (item>data[z]-1)
         {
           item= rnd.nextInt(data[z]);
         }
        if (item<0)
         {
            item= rnd.nextInt(data[z]);
         } 
             
         m_new_tc[z]= Integer.toString(item);
      }  
     
     // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<m_new_tc.length;x++)
        {
           if (x>0)
             perturbed_tc = perturbed_tc +":"+m_new_tc[x];
           else
             perturbed_tc = m_new_tc[x];
        }

          
     return perturbed_tc;
   }

//*****************************************************************
//         SEARCH USING FLOWER POLLINATION
//*****************************************************************
 public static void search_FlowerPollination()
 {

    String current_tc="";
    int weight_current_tc=0;
    String new_tc="";
    int weight_new_tc=0;
    String best_tc="";
    
    // initialize population in history memory
    int loop=0;
    while (loop<memory_size)
      {
         String tc=generate_random_test_case();     
         // check tc does not contain constrai nts
         // will generate another candidate tc instead
         if (!contain_constraints(tc))
           {  
            int cur_weight = check_weight(tc);
            String memory=tc+"="+cur_weight;
            history_memory.add(memory);
            loop++;
           } 
       } 
   
  int count_tc=0;    
  while (!interaction_element_list.isEmpty()) 
  {    
     
     for (loop=0;loop<iteration;loop++)
     {  
       for (int idx=0;idx< memory_size;idx++)
         {  
           String[] memory = history_memory.get(idx).split("=");
           current_tc=memory[0];
           weight_current_tc=Integer.parseInt(memory[1]);        
           Random r = new Random();
           int attempt=0;
           boolean exit_loop=false;
           while(exit_loop!=true)
             {  
               if (r.nextDouble()<pa)
                {               
                  best_tc=find_best_test_case(); 
                  new_tc=generate_global_pollination(current_tc,best_tc);
                  weight_new_tc=check_weight(new_tc);
                } 
               else    
                { 
                  r =new Random();  
                  // find two random peer
                  int k=r.nextInt(memory_size);
	          int l=r.nextInt(memory_size);
                  while (k==l)
	            {
		      k=r.nextInt(memory_size);
	   	      if (k!=l)
                      break;
                    }  
           
                  String[] peer1 = history_memory.get(k).split("=");
                  String[] peer2 = history_memory.get(l).split("=");
                  String peer_tc1=peer1[0];
                  String peer_tc2=peer2[0];  
                    
                  new_tc=generate_local_pollination(current_tc,peer_tc1,peer_tc2);
                  weight_new_tc=check_weight(new_tc);
                }
                
               if (!contain_constraints(new_tc))
                   exit_loop=true;
               
               attempt++;
               if (attempt>max_attempt)
                {  
                  System.out.println ("Non converging. Exiting program");
                  System.exit(0);
                } 
             }  
           
            if (weight_current_tc<weight_new_tc)
             {
              //  System.out.println ("Memory updated with better values");
                String pop_value=new_tc+"="+weight_new_tc;
                history_memory.set(idx,pop_value);
             } 
            
          }

      }
        best_tc=get_best_test_case_();
      //  System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
        final_test_suite_list.add (best_tc);
        remove_interaction (best_tc,interaction_element_list);
        update_overall_weight();
       // System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
        count_tc++;

    }  
 }       
   
  //*****************************************************************
  //         GLOBAL POLLINATION OPERATOR
  //*****************************************************************
 public static String generate_global_pollination (String tc, String best_tc)
   {
     int item;
     Random rnd = new Random();
     
     String [] c_tc = tc.split(":");
     String [] b_tc = best_tc.split (":");
     for (int z=0;z<c_tc.length;z++)
     {  
        item=Integer.parseInt(c_tc[z])+(int)(LevyFlight()*(Integer.parseInt(b_tc[z])-Integer.parseInt(c_tc[z])));
        if (item>data[z]-1)
          {
            item= rnd.nextInt(data[z]);
          }
        if (item<0)
          {
            item= rnd.nextInt(data[z]);
          } 
         c_tc[z]= Integer.toString(item);     
        
      }  
     
     // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<c_tc.length;x++)
        {
           if (x>0)
             perturbed_tc = perturbed_tc +":"+c_tc[x];
           else
             perturbed_tc = c_tc[x];
        }
          
     return perturbed_tc;
   }
 
 
  //*****************************************************************
  //         LOCAL POLLINATION OPERATOR
  //*****************************************************************
 public static String generate_local_pollination (String tc, String peer_tc1, String peer_tc2)
   {
     int item;
     Random rnd = new Random();
     
     String [] c_tc = tc.split(":");
     String [] p_tc1 = peer_tc1.split (":");
     String [] p_tc2 = peer_tc2.split (":");
     
     for (int z=0;z<c_tc.length;z++)
     {  
        item=Integer.parseInt(c_tc[z])+(int)(rnd.nextDouble()*(Integer.parseInt(p_tc1[z])-Integer.parseInt(p_tc2[z])));
        if (item>data[z]-1)
          {
            item= rnd.nextInt(data[z]);
          }
        if (item<0)
          {
            item= rnd.nextInt(data[z]);
          } 
        c_tc[z]= Integer.toString(item);     
             
      }  
     // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<c_tc.length;x++)
        {
           if (x>0)
             perturbed_tc = perturbed_tc +":"+c_tc[x];
           else
             perturbed_tc = c_tc[x];
        }
          
     return perturbed_tc;
   }
 
 
 //*****************************************************************
 //         SEARCH USING SINE COSINE
 //*****************************************************************
 public static void search_SineCosine()
 {
    String current_tc="";
    int weight_current_tc=0;
    String new_tc="";
    int weight_new_tc=0;
    String best_tc="";
    
    // initialize population in history memory
    int loop=0;
    while (loop<memory_size)
      {
         String tc=generate_random_test_case();     
         // check tc does not contain constrai nts
         // will generate another candidate tc instead
         if (!contain_constraints(tc))
           {  
            int cur_weight = check_weight(tc);
            String memory=tc+"="+cur_weight;
            history_memory.add(memory);
            loop++;
           } 
       } 
   
  int count_tc=0;    
  while (!interaction_element_list.isEmpty()) 
  {    
     
     for (loop=0;loop<iteration;loop++)
     {  
       r1= magnitude - (int)(loop*magnitude/iteration); 
       for (int idx=0;idx< memory_size;idx++)
         {  
           String[] memory = history_memory.get(idx).split("=");
           current_tc=memory[0];
           weight_current_tc=Integer.parseInt(memory[1]);        
           Random r = new Random();
           int attempt=0;
           boolean exit_loop=false;
           while(exit_loop!=true)
             {  
               if (r.nextDouble()<0.5)
                {               
                  new_tc=generate_sine(current_tc);
                  weight_new_tc=check_weight(new_tc);
                } 
               else    
                { 
                  new_tc=generate_cosine(current_tc);
                  weight_new_tc=check_weight(new_tc);
                }
                
               if (!contain_constraints(new_tc))
                   exit_loop=true;
               
               attempt++;
               if (attempt>max_attempt)
                {  
                  System.out.println ("Non converging. Exiting program");
                  System.exit(0);
                } 
             }  
           
            if (weight_current_tc<weight_new_tc)
             {
               // System.out.println ("Memory updated with better values");
                String pop_value=new_tc+"="+weight_new_tc;
                history_memory.set(idx,pop_value);
             } 
          }

       }
       best_tc=get_best_test_case_(); 
      // System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
       final_test_suite_list.add (best_tc);
       remove_interaction (best_tc,interaction_element_list);
       update_overall_weight();
      // System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
       count_tc++;

    }  
 }       
         
  //*****************************************************************
  //         SINE OPERATOR
  //*****************************************************************
 public static String generate_sine (String tc)
   {
     int item;
     Random rnd = new Random();
     String best_tc = find_best_test_case();
     
     String [] ar_tc = tc.split(":");
     String [] b_tc = best_tc.split (":");
     for (int z=0;z<ar_tc.length;z++)
     {   
        
        item = Integer.parseInt(ar_tc[z]);
        double r2= 180*rnd.nextDouble()/3.14;
        double r3= 180*rnd.nextDouble()/3.14;
        item=item + (int)Math.floor(r1*Math.sin(r2)*Math.abs(r3*Integer.parseInt(b_tc[z])-Integer.parseInt(ar_tc[z])));
                
        if ((item>=data[z])|| (item<0)) 
          continue;
        else     
          ar_tc[z]= Integer.toString(item);
             
      }  
     
     // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<ar_tc.length;x++)
        {
           if (x>0)
             perturbed_tc = perturbed_tc +":"+ar_tc[x];
           else
             perturbed_tc = ar_tc[x];
        }
          
     return perturbed_tc;
   }
   
//*****************************************************************
//         COSINE OPERATOR
//*****************************************************************
 public static String generate_cosine (String tc)
   {
     int item;
     Random rnd = new Random();
     String best_tc = find_best_test_case();
     
     String [] ar_tc = tc.split(":");
     String [] b_tc = best_tc.split (":");
     for (int z=0;z<ar_tc.length;z++)
     {   
        
        item = Integer.parseInt(ar_tc[z]);
        double r2= magnitude*Math.PI*rnd.nextDouble();
        double r3= magnitude*rnd.nextDouble();
        item=item + (int)Math.floor(r1*Math.cos(r2)*Math.abs(r3*Integer.parseInt(b_tc[z])-Integer.parseInt(ar_tc[z])));
                
        if ((item>=data[z])|| (item<0)) 
          continue;
        else     
          ar_tc[z]= Integer.toString(item);
             
      }  
     
     // reconstruct test case
      String perturbed_tc="";
      for (int x=0;x<ar_tc.length;x++)
        {
           if (x>0)
             perturbed_tc = perturbed_tc +":"+ar_tc[x];
           else
             perturbed_tc = ar_tc[x];
        }

          
     return perturbed_tc;
   }
   
 
  //*****************************************************************
  //          SEARCH USING LHAC
  //*****************************************************************
 public static void search_LAHC()
 {
   
  int min_weight;
  int local_best_weight=0;
  int index_min_weight;
  String current_tc="",best_tc="", local_best_tc="";
  int count_tc=0;
  int index_pair;
  int max_size;
  
  while (!interaction_element_list.isEmpty()) 
    {    
      
      //int index_pair =0;   
     //int max_size =interaction_element_list.size();
     //Random generator = new Random();
     //int index_pair=generator.nextInt(max_size);
      
     //String s = interaction_element_list.get(index_pair);
         
     // generate late history value
     // store index of min weight
     min_weight=binary_cmd_list.size();
     index_min_weight=0;
     history_memory.clear();
     
     // generate initial population in memory history
     // in each interaction element selected
     int loop=0;
     while (loop<memory_size)
      {
         max_size =interaction_element_list.size();
         Random generator = new Random();
         index_pair=generator.nextInt(max_size);
      
         String s = interaction_element_list.get(index_pair);
     
         String tc=generate_neighbour (s);
        
         // check tc does not contain constrai nts
         // will generate another candidate tc instead
         if (!contain_constraints(tc))
           {  
            int cur_weight = check_weight(tc);
            if (cur_weight<min_weight)
             { 
              min_weight=cur_weight;
              index_min_weight=loop;
             }
            String memory=tc+"="+cur_weight;
            history_memory.add(memory);
            // format of history memory -> test_case = weight
            loop++;
           } 
       }   
     
     
     // Do iterations until defined iteration is completed
     int index=0;
     //int max_size =interaction_element_list.size();
     
     while (!interaction_element_list.isEmpty())
     {
        // index_pair=0;
        // String s = interaction_element_list.get(index_pair);
         Random generator = new Random();
         
         max_size =interaction_element_list.size();
         index_pair=generator.nextInt(max_size);
         String s = interaction_element_list.get(index_pair);
         
         current_tc = generate_neighbour(s);
         // check the past objective value
         int v = index % memory_size;
         String[] memory = history_memory.get(v).split("=");
         int past_objective_value=Integer.parseInt(memory[1]);
         
         // max weight is found .. no need to iterate all
         if (check_weight(current_tc)==overall_best_weight|| past_objective_value==overall_best_weight)
           {
              complete=true; 
              System.out.println ("Early exit from iteration = "+index);
              if (past_objective_value==overall_best_weight)
               best_tc=memory[0];
              else 
               best_tc=current_tc;
           }  
         else
           {  
            // current tc is better than the one in memory
            if (check_weight(current_tc)> past_objective_value)
              {
                local_best_tc = current_tc;
                local_best_weight=check_weight(local_best_tc);
                //replace the memory with current tc
                if (!contain_constraints(local_best_tc))
                   history_memory.set(v,local_best_tc+"="+local_best_weight);
              }
            else
              {
                 // take the better and improvise for better solution 
               current_tc=memory[0]; // memory[0]=test case, memory[1]= weight     
               local_best_tc = memory[0];
               local_best_weight = Integer.parseInt(memory[1]);
              }      
            
            // pertubate current solution -
              current_tc=pertubate_solution1(current_tc);
              int current_weight = check_weight(current_tc);
         
            // global best must come from local best
            if (local_best_weight>current_weight)
            {
               // System.out.println ("["+index+"] Upgrading Local Best -> Global Best");  
                current_tc=local_best_tc;  
                current_weight = local_best_weight;
            } 
            
            // check current_tc does not contain constraints
            if (!contain_constraints (current_tc))
             {  
                 memory = history_memory.get(index_min_weight).split("=");
                 int worst_weight = Integer.parseInt(memory[1]);
            
                 // replace the worst weight in memory
                 if (current_weight>worst_weight)
                  {  
                    history_memory.set(index_min_weight,current_tc+"="+current_weight);
                    // find new index min 
                    index_min_weight = get_index_min_weight(history_memory);
                  }
              }
           // else
              //System.out.println ("Found constraints...regenerating new test case");
          }
              
          if (index>=iteration)
          {
             best_tc=get_best_test_case(history_memory); 
            // System.out.println ("Complete iteration ="+index);
             break;
          }  
          index++;
       }   
      
      
     //  System.out.println ("[Id="+count_tc+"] Best Test Case="+best_tc+" [Weight="+check_weight(best_tc)+"]");
       final_test_suite_list.add (best_tc);
       remove_interaction (best_tc,interaction_element_list);
      // System.out.println ("Current uncovered interaction ="+interaction_element_list.size());
       complete=false;
       count_tc++;
        
     }
  
 }       
 
}